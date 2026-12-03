import java.util.List;

sealed interface Stmt {
    int line();
    record Let(String name, Expr value, int line) implements Stmt {
    }
    record Display(Expr value, int line) implements Stmt {
    }
    record Assign(String name, Expr value, int line) implements Stmt {
    }
    record Comment(String comment, int line) implements Stmt {
    }
    record If(Expr condition, Stmt then, Stmt otherwise, int line) implements Stmt {
    }
    record Block(List<Stmt> statements, int line) implements Stmt{
    }
    record While(Expr condition, Stmt then, int line) implements Stmt{
    }
}