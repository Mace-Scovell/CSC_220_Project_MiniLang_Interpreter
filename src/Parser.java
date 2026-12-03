import java.util.ArrayList;
import java.util.List;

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
class Parser {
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
            return new Stmt.Let(name.text(), value, previous().line());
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
            return new Stmt.Display(value, previous().line());
        }
        if (match(TokenType.IF, TokenType.ELIF)) {
            Token temp = previous();
            consume(TokenType.LPAREN, "Expected '(' after 'if'.");
            Expr condition = expression();
            consume(TokenType.RPAREN, "Expected ')' after condition.");
            Stmt thenBranch = statement();
            Stmt elseBranch = null;
            if (match(TokenType.ELSE, TokenType.ELIF)) {
                elseBranch = statement();
            }
            return new Stmt.If(condition, thenBranch, elseBranch, temp.line());
        }
        if (match(TokenType.LBRACKET)) {
            Token temp = previous();
            List<Stmt> statements = new ArrayList<>();
            while (!match(TokenType.RBRACKET, TokenType.EOF)) {
                statements.add(statement());
            }
            current--;
            consume(TokenType.RBRACKET, "Expected '}' to close block but found '" + peek().text() + "'.");
            return new Stmt.Block(statements, temp.line());
        }
        if (match(TokenType.WHILE)) {
            Token temp = previous();
            consume(TokenType.LPAREN, "Expected '(' after 'if'.");
            Expr condition = expression();
            consume(TokenType.RPAREN, "Expected ')' after condition.");
            Stmt thenBranch = statement();
            return new Stmt.While(condition, thenBranch, temp.line());
        }
        if (match(TokenType.IDENTIFIER)) {
            Token name = previous();
            consume(TokenType.EQUALS, "Expected '=' after variable name.");
            Expr value = expression();
            consume(TokenType.SEMICOLON, "Expected ';' after value.");
            return new Stmt.Assign(name.text(), value, name.line());
        }
        if (match(TokenType.COMMENT)) {
            Token comment = previous();
            return new Stmt.Comment(comment.text(), comment.line());
        }
        // If token does not match known token types, throw error
        throw new LangError(peek().line(), "Expected a statement but found '" + peek().text() + "'.");
    
    
        if (match(TokenType.IDENTIFIER)) {
            Token name = previous();
        
            if (match(TokenType.LPAREN)) {
                java.util.List<Expr> arguments = new java.util.ArrayList<>();
        
                if (!check(TokenType.RPAREN)) {
                    do {
                        arguments.add(expression());
                    } while (match(TokenType.COMMA));
                }
        
                consume(TokenType.RPAREN, "Expected ')' after function arguments.");
                return new Expr.Call(name.text(), arguments, name.line());
            }
        
            return new Expr.Var(name.text(), name.line());
        }    
    }

    private Expr expression() {
        return or();
    }

    private Expr or() {
        Expr left = and();

        while (match(TokenType.OR)) {
            Token op = previous();
            Expr right = and();
            left = new Expr.Logical(left, op.type(), right, op.line());
        }
        return left;
    }

    private Expr and() {
        Expr left = equalTo();

        while (match(TokenType.AND)) {
            Token op = previous();
            Expr right = equalTo();
            left = new Expr.Logical(left, op.type(), right, op.line());
        }
        return left;
    }

    private Expr equalTo() {
        Expr left = compareTo();

        while (match(TokenType.EQUALTO, TokenType.NEQUALTO)) {
            Token op = previous();
            Expr right = compareTo();
            left = new Expr.Binary(left, op.type(), right, op.line());
        }
        return left;
    }

    private Expr compareTo() {
        Expr left = addition();

        while (match(TokenType.LESS, TokenType.LEQUAL, TokenType.GREATER, TokenType.GEQUAL)) {
            Token op = previous();
            Expr right = compareTo();
            left = new Expr.Binary(left, op.type(), right, op.line());
        }
        return left;
    }

    private Expr addition() {
        // Create new expression for left side terms of equation
        Expr left = term();
        // Check if current token is PLUS or MINUS, indicating addition or subtraction, and move to next token
        while (match(TokenType.PLUS, TokenType.MINUS)) {
            // Get operator from previous token
            Token op = previous();
            // Create new expression for right side terms of equation
            Expr right = term();
            // Update created expression to Binary expression of left side terms + operator + right side terms
            left = new Expr.Binary(left, op.type(), right, op.line());
        }
        // Return created expression
        return left;
    }

    private Expr term() {
        // Create new expression for left side unary of equation
        Expr left = unary();
        // Check if current token is STAR or SLASH, indicating multiplication or division, and move to next token
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.PERCENT, TokenType.CARROT)) {
            // Get operator from previous token
            Token op = previous();
            // Create new expression for right side unary of equation
            Expr right = unary();
            // Update created expression to Binary expression of left side unary + operator + right side unary
            left = new Expr.Binary(left, op.type(), right, op.line());
        }
        // Return created expression
        return left;
    }

    private Expr unary() {
        if (match(TokenType.NOT)) {
            return new Expr.Un(previous().type(), unary(), previous().line());
        }
        // Check if current token is MINUS, indicating a negative number, and move to next token
        if (match(TokenType.MINUS)) {
            return new Expr.Un(previous().type(), unary(), previous().line());
            // Get previous token for line number
//            Token op = previous();
            // Return Binary expression of 0 - the current token
//            return new Expr.Binary(new Expr.Num(0, op.line()), TokenType.MINUS, unary(), op.line());
        }
        // Return primary expression containing numbers, variables, and parentheses
        return primary();
    }

    private Expr primary() {
        // Check if current token is of type NUMBER and move to next token
        if (match(TokenType.NUMBER)) {
            // Return value of previous token as double
            return new Expr.Num(Double.parseDouble(previous().text()), previous().line());
        }
        if (match(TokenType.TRUE, TokenType.FALSE)) {
            if (previous().type().equals(TokenType.TRUE)) {
                return new Expr.Bool(true, previous().line());
            } else {
                return new Expr.Bool(false, previous().line());
            }
        }
        // Check if current token is of type IDENTIFIER and move to next token
        if (match(TokenType.IDENTIFIER, TokenType.STRING)) {
            // Return previous token
            if (previous().type().equals(TokenType.STRING)) {
                return new Expr.Str(previous().text(), previous().line());
            } else {
                return new Expr.Var(previous().text(), previous().line());
            }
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

 

    // abs(x)
    public static double abs(double x) {
        return (x < 0) ? -x : x;
    }

    // min(x, y)
    public static double min(double x, double y) {
        return (x < y) ? x : y;
    }

    // max(x, y)
    public static double max(double x, double y) {
        return (x > y) ? x : y;
    }

    // pow(x, y) - integer exponents
    public static double pow(double base, int exp) {
        double result = 1;

        if (exp >= 0) {
            for (int i = 0; i < exp; i++) {
                result *= base;
            }
        } else {
            for (int i = 0; i < -exp; i++) {
                result *= base;
            }
            result = 1 / result;
        }

        return result;
    }

    // sqrt(x) using Newton-Raphson Method
    public static double sqrt(double x) {
        if (x < 0) {
            throw new RuntimeException(
                "Error: Cannot take square root of a negative number."
            );
        }

        if (x == 0) {
            return 0;
        }

        double guess = x / 2.0;

        for (int i = 0; i < 20; i++) {
            guess = (guess + x / guess) / 2.0;
        }

        return guess;
    }

    // Custom Function: factorial(x)
    public static double factorial(int n) {
        if (n < 0) {
            throw new RuntimeException(
                "Error: Factorial requires a non-negative integer."
            );
        }

        double result = 1;

        for (int i = 2; i <= n; i++) {
            result *= i;
        }

        return result;
    }
