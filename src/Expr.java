import java.util.List;

// ---------------------------------------------------------------
// AST nodes
// ---------------------------------------------------------------
sealed interface Expr {
    int line();
    record Num(double value, int line) implements Expr {
    }
    record Var(String name, int line) implements Expr {
    }
    record Binary(Expr left, TokenType op, Expr right, int line) implements Expr {
    }
    record Str(String str, int line) implements Expr {
    }
    record Logical(Expr left, TokenType op, Expr right, int line) implements Expr {
    }
    record Bool(boolean bool, int line) implements Expr {
    }
    record Un(TokenType op, Expr operand, int line) implements Expr {
    }
    record Call(String name, List<Expr> args, int line) implements Expr {
    }
}