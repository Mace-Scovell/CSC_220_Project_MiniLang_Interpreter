import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import java.util.*;

public class MiniLang {
    // ---------------------------------------------------------------
    // Errors
    // ---------------------------------------------------------------
    static class LangError extends RuntimeException {
        LangError(int line, String message) {
            super("[line " + line + "] Error: " + message);
        }
    }

    // ---------------------------------------------------------------
    // Tokens
    // ---------------------------------------------------------------
    enum TokenType {
        LET, DISPLAY, IDENTIFIER, NUMBER,
        EQUALS, PLUS, MINUS, STAR, SLASH,
        LPAREN, RPAREN, SEMICOLON, EOF
    }

    record Token(TokenType type, String text, int line) {}

    // ---------------------------------------------------------------
    // Lexer: characters -> tokens
    // ---------------------------------------------------------------
    static class Lexer {
        private static final Map<String, TokenType> KEYWORDS = Map.of(
                "let", TokenType.LET,
                "display", TokenType.DISPLAY
        );

        private final String src;
        private int pos = 0;
        private int line = 1;

        Lexer(String src) { this.src = src; }

        List<Token> tokenize() {
            List<Token> tokens = new ArrayList<>();

            while (pos < src.length()) {
                char c = src.charAt(pos);

                if (c == '\n') {
                    line++;
                    pos++;
                } else if (Character.isWhitespace(c)) {
                    pos++;
                } else if (Character.isDigit(c)) {
                    int start = pos;
                    while (pos < src.length()
                            && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) {
                        pos++;
                    }
                    tokens.add(new Token(TokenType.NUMBER, src.substring(start, pos), line));
                } else if (Character.isLetter(c) || c == '_') {
                    int start = pos;
                    while (pos < src.length()
                            && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) {
                        pos++;
                    }
                    String word = src.substring(start, pos);
                    TokenType type = KEYWORDS.getOrDefault(word, TokenType.IDENTIFIER);
                    tokens.add(new Token(type, word, line));
                } else {
                    TokenType type = switch (c) {
                        case '=' -> TokenType.EQUALS;
                        case '+' -> TokenType.PLUS;
                        case '-' -> TokenType.MINUS;
                        case '*' -> TokenType.STAR;
                        case '/' -> TokenType.SLASH;
                        case '(' -> TokenType.LPAREN;
                        case ')' -> TokenType.RPAREN;
                        case ';' -> TokenType.SEMICOLON;
                        default -> throw new LangError(line, "Unexpected character '" + c + "'.");
                    };
                    tokens.add(new Token(type, String.valueOf(c), line));
                    pos++;
                }
            }

            tokens.add(new Token(TokenType.EOF, "", line));
            return tokens;
        }
    }

    // ---------------------------------------------------------------
    // AST nodes
    // ---------------------------------------------------------------
    sealed interface Expr {
        record Num(double value) implements Expr {}
        record Var(String name, int line) implements Expr {}
        record Binary(Expr left, char op, Expr right, int line) implements Expr {}
    }

    sealed interface Stmt {
        record Let(String name, Expr value) implements Stmt {}
        record Display(Expr value) implements Stmt {}
    }

    // ---------------------------------------------------------------
    // Parser (recursive descent): tokens -> AST
    //
    //   program    -> statement* EOF
    //   statement  -> "let" IDENT "=" expression ";"
    //               | "display" "(" expression ")" ";"
    //   expression -> term ( ("+" | "-") term )*
    //   term       -> unary ( ("*" | "/") unary )*
    //   unary      -> "-" unary | primary
    //   primary    -> NUMBER | IDENT | "(" expression ")"
    // ---------------------------------------------------------------
    static class Parser {
        private final List<Token> tokens;
        private int current = 0;

        Parser(List<Token> tokens) { this.tokens = tokens; }

        List<Stmt> parse() {
            List<Stmt> statements = new ArrayList<>();
            while (!check(TokenType.EOF)) {
                statements.add(statement());
            }
            return statements;
        }

        private Stmt statement() {
            if (match(TokenType.LET)) {
                Token name = consume(TokenType.IDENTIFIER, "Expected a variable name after 'let'.");
                consume(TokenType.EQUALS, "Expected '=' after variable name.");
                Expr value = expression();
                consume(TokenType.SEMICOLON, "Expected ';' after value.");
                return new Stmt.Let(name.text(), value);
            }
            if (match(TokenType.DISPLAY)) {
                consume(TokenType.LPAREN, "Expected '(' after 'display'.");
                Expr value = expression();
                consume(TokenType.RPAREN, "Expected ')' after expression.");
                consume(TokenType.SEMICOLON, "Expected ';' after display.");
                return new Stmt.Display(value);
            }
            throw new LangError(peek().line(), "Expected a statement but found '" + peek().text() + "'.");
        }

        private Expr expression() {
            Expr left = term();
            while (match(TokenType.PLUS, TokenType.MINUS)) {
                Token op = previous();
                Expr right = term();
                left = new Expr.Binary(left, op.text().charAt(0), right, op.line());
            }
            return left;
        }

        private Expr term() {
            Expr left = unary();
            while (match(TokenType.STAR, TokenType.SLASH)) {
                Token op = previous();
                Expr right = unary();
                left = new Expr.Binary(left, op.text().charAt(0), right, op.line());
            }
            return left;
        }

        private Expr unary() {
            if (match(TokenType.MINUS)) {
                Token op = previous();
                // -x is treated as 0 - x
                return new Expr.Binary(new Expr.Num(0), '-', unary(), op.line());
            }
            return primary();
        }

        private Expr primary() {
            if (match(TokenType.NUMBER)) {
                return new Expr.Num(Double.parseDouble(previous().text()));
            }
            if (match(TokenType.IDENTIFIER)) {
                return new Expr.Var(previous().text(), previous().line());
            }
            if (match(TokenType.LPAREN)) {
                Expr inner = expression();
                consume(TokenType.RPAREN, "Expected ')' after expression.");
                return inner;
            }
            throw new LangError(peek().line(), "Expected an expression but found '" + peek().text() + "'.");
        }

        // --- helpers ---
        private boolean match(TokenType... types) {
            for (TokenType t : types) {
                if (check(t)) {
                    current++;
                    return true;
                }
            }
            return false;
        }

        private boolean check(TokenType type) { return peek().type() == type; }
        private Token peek() { return tokens.get(current); }
        private Token previous() { return tokens.get(current - 1); }

        private Token consume(TokenType type, String message) {
            if (check(type)) return tokens.get(current++);
            throw new LangError(peek().line(), message);
        }
    }

    // ---------------------------------------------------------------
    // Interpreter: walks the AST and runs it
    // ---------------------------------------------------------------
    static class Interpreter {
        private final Map<String, Double> vars = new HashMap<>();

        void run(List<Stmt> program) {
            for (Stmt s : program) exec(s);
        }

        private void exec(Stmt s) {
            if (s instanceof Stmt.Let let) {
                vars.put(let.name(), eval(let.value()));
            } else if (s instanceof Stmt.Display d) {
                System.out.println(format(eval(d.value())));
            }
        }

        private double eval(Expr e) {
            if (e instanceof Expr.Num n) return n.value();

            if (e instanceof Expr.Var v) {
                Double value = vars.get(v.name());
                if (value == null) throw new LangError(v.line(), "Undefined variable '" + v.name() + "'.");
                return value;
            }

            Expr.Binary b = (Expr.Binary) e;
            double l = eval(b.left());
            double r = eval(b.right());
            return switch (b.op()) {
                case '+' -> l + r;
                case '-' -> l - r;
                case '*' -> l * r;
                case '/' -> {
                    if (r == 0) throw new LangError(b.line(), "Division by zero.");
                    yield l / r;
                }
                default -> throw new LangError(b.line(), "Unknown operator '" + b.op() + "'.");
            };
        }

        // Print 8.0 as "8" but keep 2.5 as "2.5"
        private String format(double d) {
            if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf((long) d);
            return String.valueOf(d);
        }
    }

    // ---------------------------------------------------------------
    // Entry point
    // ---------------------------------------------------------------
    public static void main(String[] args) throws Exception {
        Scanner kb = new Scanner(System.in);
        System.out.printf("Path to MiniLang compatible file: ");
        String path = kb.nextLine();
        String source = Files.readString(Path.of(path));


        try {
            List<Token> tokens = new Lexer(source).tokenize();
            // Uncomment to debug the lexer:
            // tokens.forEach(System.out::println);

            List<Stmt> program = new Parser(tokens).parse();
            // Uncomment to debug the parser:
            // program.forEach(System.out::println);

            new Interpreter().run(program);
        } catch (LangError err) {
            System.err.println(err.getMessage());
            System.exit(1);
        }
    }
}

