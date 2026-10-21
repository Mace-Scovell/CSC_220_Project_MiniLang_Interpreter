import java.util.HashMap;
import java.util.List;
import java.util.Map;

// ---------------------------------------------------------------
// Interpreter: walks the AST and runs it
// ---------------------------------------------------------------
class Interpreter {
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
            case '%' -> l % r;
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