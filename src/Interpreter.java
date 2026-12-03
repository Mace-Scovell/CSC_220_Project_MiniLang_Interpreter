import java.util.List;
import java.util.Objects;

// ---------------------------------------------------------------
// Interpreter: walks the AST and runs it
// ---------------------------------------------------------------
class Interpreter {
    private Environment env = new Environment(null);

    void run(List<Stmt> program) {
        // Run through list of statements
        for (Stmt s : program) {
            // Execute statement
            exec(s);
        }
    }

    private void exec(Stmt s) {
        switch (s) {
            case Stmt.Let(String name, Expr value, int line) -> env.define(name, eval(value), line);
            case Stmt.Display(Expr value, _) -> System.out.println(format(eval(value)));
            case Stmt.Block(List<Stmt> statements, _) -> {
                Environment previous = env;
                try {
                    env = new Environment(previous);
                    for (Stmt statement : statements) {
                        exec(statement);
                    }
                }
                finally {
                    env = previous;
                }
            }
            case Stmt.If(Expr condition, Stmt then, Stmt otherwise, int line) -> {
                if (eval(condition) instanceof Boolean) {
                    if ((boolean) eval(condition)) {
                        exec(then);
                    } else if (otherwise != null){
                        exec(otherwise);
                    }
                } else {
                    throw new LangError(line, "Logic '" + condition + "' not produce boolean output");
                }
            }
            case Stmt.While(Expr condition, Stmt then, _) -> {
                while ((boolean) eval(condition)) {
                    exec(then);
                }
            }
            case Stmt.Assign(String name, Expr value, int line) -> env.assign(name, eval(value), line);
            case Stmt.Comment ignored -> {
            }
            default -> throw new LangError(s.line(), "Unexpected statement '" + s + "'.");
        }
    }

    private Object eval(Expr e) {
        // If expression is an instance of type Number
        switch (e) {
            case Expr.Num(double value, _) -> {
                // Return value of expression as double
                return value;
            }
            case Expr.Str(String str, _) -> {
                return str;
            }
            case Expr.Bool(boolean bool, _) -> {
                return bool;
            }
            // If expression is an instance type Variable
            case Expr.Var(String name, int line) -> {
                // Get value of variable from map using variable name
                Object value = env.get(name, line);
                // Check if variable was initialized
                if (value == null) {
                    // If not initialized, thrown an error
                    throw new LangError(line, "Undefined variable '" + name + "'.");
                }
                if (value instanceof Expr) {
                    value = eval((Expr) value);
                }
                // Return value of variable
                return value;
            }
            case Expr.Logical(Expr left, TokenType op, Expr right, int line) -> {
                if (!(eval(left) instanceof Boolean)) {
                    throw new LangError(line, "Expression '" + left + "' is not a boolean expression.");
                }
                if (!(eval(right) instanceof Boolean)) {
                    throw new LangError(line, "Expression '" + right + "' is not a boolean expression.");
                }
                if (op == TokenType.OR) {
                    if ((boolean) eval(left)) {
                        return true;
                    } else {
                        return eval(right);
                    }
                }
                if (op == TokenType.AND) {
                    if ((boolean) eval(left)) {
                        return eval(right);
                    } else {
                        return false;
                    }
                }
                throw new LangError(line, "Operator '" + op + "' is not acceptable logic type.");
            }
            case Expr.Un(TokenType op, Expr operand, int line) -> {
                switch (op) {
                    case TokenType.MINUS -> {
                        if (eval(operand) instanceof Double) {
                            return 0 - (double) eval(operand);
                        } else if (eval(operand) instanceof Expr.Binary || eval(operand) instanceof Expr.Un || operand instanceof Expr.Var){
                            return 0 - (double) eval((Expr) eval(operand));
                        } else {
                            throw new LangError(line, "Operand of '-' must be a number.");
                        }
                    }
                    case TokenType.NOT -> {
                        if (eval(operand) instanceof Boolean) {
                            return ! (boolean) eval(operand);
                        } else {
                            throw new LangError(line, "Operand of '!' must be a boolean.");
                        }
                    }
                    default -> throw new LangError(line, "Unknown Unary.");
                }
            }
            case null, default -> {
                // Evaluate value of left side of equation
                Object l = eval(((Expr.Binary) Objects.requireNonNull(e)).left());
                // Evaluate value of right side of equation
                Object r = eval(((Expr.Binary) e).right());
                // Evaluate left side and right side of equation using operator from equation
                return switch (((Expr.Binary) e).op()) {
                    case TokenType.PLUS -> {
                        if (l instanceof String || r instanceof String) {
                            yield l + (String) r;
                        } else {
                            requireNumbers(l, r, e.line());
                            yield (double) l + (double) r;
                        }
                    }
                    case TokenType.MINUS -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l - (double) r;
                    }
                    case TokenType.STAR -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l * (double) r;
                    }
                    case TokenType.PERCENT -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l % (double) r;
                    }
                    case TokenType.SLASH -> {
                        requireNumbers(l, r, e.line());
                        // Check for division by 0
                        if ((double) r == 0) {
                            // Throw error if dividing by 0
                            throw new LangError(e.line(), "Division by zero.");
                        }
                        yield (double) l / (double) r;
                    }
                    case TokenType.CARROT -> {
                        requireNumbers(l, r, e.line());
                        double out = (double) l;
                        for (int i = 1; i < (double) r; i++) {
                            out = out * (double) l;
                        }
                        yield out;
                    }
                    case TokenType.EQUALTO -> Objects.equals(l, r);
                    case TokenType.NEQUALTO -> !Objects.equals(l, r);
                    case TokenType.LESS -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l < (double) r;
                    }
                    case TokenType.LEQUAL -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l <= (double) r;
                    }
                    case TokenType.GREATER -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l > (double) r;
                    }
                    case TokenType.GEQUAL -> {
                        requireNumbers(l, r, e.line());
                        yield (double) l >= (double) r;
                    }
                    // Throw error if operator is not supported
                    default -> throw new LangError(e.line(), "Unknown operator '" + ((Expr.Binary) e).op() + "'.");
                };
            }
        }
    }

    private String format(Object d) {
        if (d instanceof Expr.Un || d instanceof Expr.Num) {
            Object temp = eval((Expr) d);
            if ((double) temp == Math.floor((double) temp) && !Double.isInfinite((double) temp)) {
                // Return double without trailing zeros
                return String.valueOf((long) (double) temp);
            }
        }
        // Check if object is double
        if (d instanceof Double) {
            // Check if double can be simplified
            if ((double) d == Math.floor((double) d) && !Double.isInfinite((double) d)) {
                // Return double without trailing zeros
                return String.valueOf((long) (double) d);
            }
        }
        // Return object as normal
        return String.valueOf(d);
    }

    private void requireNumbers(Object left, Object right, int line) {
        if (!left.getClass().equals(Double.class) ) {
            throw new LangError(line, "Operand '" + left + "' is not a number.");
        } else if (!right.getClass().equals(Double.class)) {
            throw new LangError(line, "Operand '" + right + "' is not a number.");
        }
    }

//    private Object evalValue(Expr value) {
//        if (value instanceof Expr.Str(String str)) {
//            return str;
//        }
//        return eval(value);
//    }
    switch (functionName) {

    case "abs":
        return BuiltInFunctions.abs(arg1);

    case "sqrt":
        return BuiltInFunctions.sqrt(arg1);

    case "min":
        return BuiltInFunctions.min(arg1, arg2);

    case "max":
        return BuiltInFunctions.max(arg1, arg2);

    case "pow":
        return BuiltInFunctions.pow(arg1, (int)arg2);

    case "factorial":
        return BuiltInFunctions.factorial((int)arg1);

    default:
        throw new RuntimeException(
            "Error: Unknown function '" + functionName + "'"
        );
}
}
