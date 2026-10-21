sealed interface Stmt {
    record Let(String name, Expr value) implements Stmt {
    }
    record Display(Expr value) implements Stmt {
    }
}