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

    record Token(TokenType type, String text, int line) {
    }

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

        Lexer(String src) {
            this.src = src;
        }

        List<Token> tokenize() {
            List<Token> tokens = new ArrayList<>();

            while (pos < src.length()) {
                char c = src.charAt(pos);

                // If character is line return, increase line number and character position
                if (c == '\n') {
                    line++;
                    pos++;
                }
                // If character is whitespace, increase character position
                else if (Character.isWhitespace(c)) {
                    pos++;
                }
                // If character is a digit
                else if (Character.isDigit(c)) {
                    // Take starting position of number
                    int start = pos;
                    // Advance position till we find the next non number character or reach end of file
                    while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) {
                        pos++;
                    }
                    // Create new token, type = NUMBER, string = the found number, line = current line number
                    tokens.add(new Token(TokenType.NUMBER, src.substring(start, pos), line));
                }
                // If character is a letter or underscore
                else if (Character.isLetter(c) || c == '_') {
                    // Take starting position of letter
                    int start = pos;
                    // Advance position till we find the next character that is not a letter, number, or underscore, or we reach the end of the file
                    while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) {
                        pos++;
                    }
                    // Extract found word into substring
                    String word = src.substring(start, pos);
                    // Check if found word is a known KEYWORD (LET, DISPLAY, etc.) Return IDENTIFIER if not a known KEYWORD
                    TokenType type = KEYWORDS.getOrDefault(word, TokenType.IDENTIFIER);
                    // Create new token, type = KEYWORD/IDENTIFIER, string = the found word, line = current line number
                    tokens.add(new Token(type, word, line));
                }
                // If character is a special character
                else {
                    // Match character to known token types
                    TokenType type = switch (c) {
                        case '=' -> TokenType.EQUALS;
                        case '+' -> TokenType.PLUS;
                        case '-' -> TokenType.MINUS;
                        case '*' -> TokenType.STAR;
                        case '/' -> TokenType.SLASH;
                        case '(' -> TokenType.LPAREN;
                        case ')' -> TokenType.RPAREN;
                        case ';' -> TokenType.SEMICOLON;
                        // Throw error if character is not a known token type
                        default -> throw new LangError(line, "Unexpected character '" + c + "'.");
                    };
                    // Create new token, type = known token type, string = the character, line = the current line
                    tokens.add(new Token(type, String.valueOf(c), line));
                    // Advance to next character
                    pos++;
                }
            }
            // Once we reach the end of the file, add a token to signify
            tokens.add(new Token(TokenType.EOF, "", line));
            return tokens;
        }
    }

    // ---------------------------------------------------------------
    // AST nodes
    // ---------------------------------------------------------------
    sealed interface Expr {
        record Num(double value) implements Expr {
        }
        record Var(String name, int line) implements Expr {
        }
        record Binary(Expr left, char op, Expr right, int line) implements Expr {
        }
    }

    sealed interface Stmt {
        record Let(String name, Expr value) implements Stmt {
        }
        record Display(Expr value) implements Stmt {
        }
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

        Parser(List<Token> tokens) {
            this.tokens = tokens;
        }

        List<Stmt> parse() {
            List<Stmt> statements = new ArrayList<>();
            // Iterate through tokens till we reach the end of file token
            while (!check(TokenType.EOF)) {
                // Turn tokens into statements
                statements.add(statement());
            }
            return statements;
        }

        private Stmt statement() {
            // Match token to known tokens
            if (match(TokenType.LET)) {
                // Check if token type matches expected type. If true, use token to make new token. If false, throw error.
                Token name = consume(TokenType.IDENTIFIER, "Expected a variable name after 'let'.");
                // Check if token type matches expected type. If true, move to next token. If false, throw error.
                consume(TokenType.EQUALS, "Expected '=' after variable name.");
                // Create new expression for equation
                Expr value = expression();
                // Check if token type matches expected type. If true, move to next token. If false, throw error.
                consume(TokenType.SEMICOLON, "Expected ';' after value.");
                // Return new statement with variable name and value
                return new Stmt.Let(name.text(), value);
            }
            if (match(TokenType.DISPLAY)) {
                // Check if token type matches expected type. If true, move to next token. If false, throw error.
                consume(TokenType.LPAREN, "Expected '(' after 'display'.");
                // Create new expression for equation
                Expr value = expression();
                // Check if token type matches expected type. If true, move to next token. If false, throw error.
                consume(TokenType.RPAREN, "Expected ')' after expression.");
                // Check if token type matches expected type. If true, move to next token. If false, throw error.
                consume(TokenType.SEMICOLON, "Expected ';' after display.");
                // Return new statement with value
                return new Stmt.Display(value);
            }
            // If token does not match known token types, throw error
            throw new LangError(peek().line(), "Expected a statement but found '" + peek().text() + "'.");
        }

        private Expr expression() {
            // Create new expression for left side terms of equation
            Expr left = term();
            // Check if current token is PLUS or MINUS, indicating addition or subtraction, and move to next token
            while (match(TokenType.PLUS, TokenType.MINUS)) {
                // Get operator from previous token
                Token op = previous();
                // Create new expression for right side terms of equation
                Expr right = term();
                // Update created expression to Binary expression of left side terms + operator + right side terms
                left = new Expr.Binary(left, op.text().charAt(0), right, op.line());
            }
            // Return created expression
            return left;
        }

        private Expr term() {
            // Create new expression for left side unary of equation
            Expr left = unary();
            // Check if current token is STAR or SLASH, indicating multiplication or division, and move to next token
            while (match(TokenType.STAR, TokenType.SLASH)) {
                // Get operator from previous token
                Token op = previous();
                // Create new expression for right side unary of equation
                Expr right = unary();
                // Update created expression to Binary expression of left side unary + operator + right side unary
                left = new Expr.Binary(left, op.text().charAt(0), right, op.line());
            }
            // Return created expression
            return left;
        }

        private Expr unary() {
            // Check if current token is MINUS, indicating a negative number, and move to next token
            if (match(TokenType.MINUS)) {
                // Get previous token for line number
                Token op = previous();
                // Return Binary expression of 0 - the current token
                return new Expr.Binary(new Expr.Num(0), '-', unary(), op.line());
            }
            // Return primary expression containing numbers, variables, and parentheses
            return primary();
        }

        private Expr primary() {
            // Check if current token is of type NUMBER and move to next token
            if (match(TokenType.NUMBER)) {
                // Return value of previous token as double
                return new Expr.Num(Double.parseDouble(previous().text()));
            }
            // Check if current token is of type IDENTIFIER and move to next token
            if (match(TokenType.IDENTIFIER)) {
                // Return previous token
                return new Expr.Var(previous().text(), previous().line());
            }
            // Check if current token is of type LPAREN and move to next token
            if (match(TokenType.LPAREN)) {
                // Make new expression for contents inside parentheses
                Expr inner = expression();
                // Check if token after inner contents is of type RPAREN. If true, move to next token. If false, return error.
                consume(TokenType.RPAREN, "Expected ')' after expression.");
                // Return inner contents
                return inner;
            }
            // Throw error if token does not match available types
            throw new LangError(peek().line(), "Expected an expression but found '" + peek().text() + "'.");
        }

        // --- helpers ---
        private boolean match(TokenType... types) {
            // Check if current token matches any of the provided token types
            for (TokenType t : types) {
                if (check(t)) {
                    // Token matched, move to next token
                    current++;
                    return true;
                }
            }
            // Token did not match
            return false;
        }

        private boolean check(TokenType type) {
            // Return if current token's type is equal to the provided token type
            return peek().type() == type;
        }
        private Token peek() {
            // Return the current token
            return tokens.get(current);
        }
        private Token previous() {
            // Return the previous token
            return tokens.get(current - 1);
        }

        private Token consume(TokenType type, String message) {
            // Check that current token type is equal to expected token type
            if (check(type)) {
                // Token type matched, return the current token and move to next token
                return tokens.get(current++);
            }
            // Token type did not match, throw error message
            throw new LangError(peek().line(), message);
        }
    }

    // ---------------------------------------------------------------
    // Interpreter: walks the AST and runs it
    // ---------------------------------------------------------------
    static class Interpreter {
        private final Map<String, Double> vars = new HashMap<>();

        void run(List<Stmt> program) {
            // Run through list of statements
            for (Stmt s : program) {
                // Execute statement
                exec(s);
            }
        }

        private void exec(Stmt s) {
            // If statement matches type LET
            if (s instanceof Stmt.Let(String name, Expr value)) {
                // Add value and name from statement to map
                vars.put(name, eval(value));
            }
            // If statement matches type DISPLAY
            else if (s instanceof Stmt.Display(Expr value)) {
                // Evaluate the statement, format the output, print to console
                System.out.println(format(eval(value)));
            }
        }

        private double eval(Expr e) {
            // If expression is an instance of type Number
            if (e instanceof Expr.Num(double value1)) {
                // Return value of expression as double
                return value1;
            }

            // If expression is an instance type Variable
            if (e instanceof Expr.Var(String name, int line)) {
                // Get value of variable from map using variable name
                Double value = vars.get(name);
                // Check if variable was initialized
                if (value == null) {
                    // If not initialized, thrown an error
                    throw new LangError(line, "Undefined variable '" + name + "'.");
                }
                // Return value of variable
                return value;
            }

            // Make a copy of the expression
            Expr.Binary b = (Expr.Binary) e;
            // Evaluate value of left side of equation
            double l = eval(b.left());
            // Evaluate value of right side of equation
            double r = eval(b.right());
            // Evaluate left side and right side of equation using operator from equation
            return switch (b.op()) {
                case '+' -> l + r;
                case '-' -> l - r;
                case '*' -> l * r;
                case '/' -> {
                    // Check for division by 0
                    if (r == 0) {
                        // Throw error if dividing by 0
                        throw new LangError(b.line(), "Division by zero.");
                    }
                    yield l / r;
                }
                // Throw error if operator is not supported
                default -> throw new LangError(b.line(), "Unknown operator '" + b.op() + "'.");
            };
        }

        private String format(double d) {
            // Check if double can be simplified
            if (d == Math.floor(d) && !Double.isInfinite(d)) {
                // Return double without trailing zeros
                return String.valueOf((long) d);
            }
            // Return double as normal
            return String.valueOf(d);
        }
    }

    // ---------------------------------------------------------------
    // Entry point
    // ---------------------------------------------------------------
    static void main(String[] args) throws Exception {
//        Scanner kb = new Scanner(System.in);
//        System.out.printf("Path to MiniLang compatible file: ");
//        String path = kb.nextLine();
        String path = "C:\\Users\\DSJM\\IdeaProjects\\CSC 220 Project - MiniLang Interpreter\\testfile.txt";
        String source = Files.readString(Path.of(path));

        try {
            // Turn file into list of tokens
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

