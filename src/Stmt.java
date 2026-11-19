sealed interface Stmt {
    record Let(String name, Expr value, int line) implements Stmt {
    }
    record Display(Expr value) implements Stmt {
    }
    record Assign(String name, Expr value, int line) implements Stmt {
    }
}