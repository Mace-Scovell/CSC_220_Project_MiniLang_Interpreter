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
            return new Stmt.Let(name.text(), value, peek().line());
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
        if (match(TokenType.IDENTIFIER)) {
            Token name = previous();
            consume(TokenType.EQUALS, "Expected '=' after variable name.");
            Expr value = expression();
            consume(TokenType.SEMICOLON, "Expected ';' after value.");
            return new Stmt.Assign(name.text(), value, name.line());
        }
        if (match(TokenType.COMMENT)) {
            return null;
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
        while (match(TokenType.STAR, TokenType.SLASH, TokenType.PERCENT, TokenType.CARROT)) {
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
        if (match(TokenType.IDENTIFIER, TokenType.STRING)) {
            // Return previous token
            if (previous().type().equals(TokenType.STRING)) {
                return new Expr.Str(previous().text());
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