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
    record Str(String text) implements Expr {
    }
}