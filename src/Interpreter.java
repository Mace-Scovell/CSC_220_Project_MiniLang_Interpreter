import java.util.ArrayList;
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
                    throw new LangError(line, "Logic '" + condition + "' does not produce boolean output");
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
        if (e instanceof Expr.Num(double value, _)) {
            // Return value of expression as double
            return value;
        }
        if (e instanceof Expr.Str(String str, _)) {
            return str;
        }
        if (e instanceof Expr.Bool(boolean bool, _)) {
            return bool;
        }
        // If expression is an instance type Variable
        if (e instanceof Expr.Var(String name, int line)) {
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
        if (e instanceof Expr.Logical(Expr left, TokenType op, Expr right, int line)) {
            if (op != TokenType.OR && op != TokenType.AND) {
                throw new LangError(line, "Operator '" + op + "' is not acceptable logic type.");
            }
            if (!(eval(left) instanceof Boolean l)) {
                throw new LangError(line, "Expression '" + left + "' is not a boolean expression.");
            }
            if (op == TokenType.OR && l) {
                return true;
            }
            if (op == TokenType.AND && !l) {
                return false;
            }
            if (!(eval(right) instanceof Boolean r)) {
                throw new LangError(line, "Expression '" + right + "' is not a boolean expression.");
            }
            return r;
        }
        if (e instanceof Expr.Un(TokenType op, Expr operand, int line)) {
            switch (op) {
                case MINUS -> {
                    Object v = eval(operand);
                    if (v instanceof Double d) {
                        return -d;
                    } else if (v instanceof Expr inner) {
                        return -(double) eval(inner);
                    } else {
                        throw new LangError(line, "Operand of '-' must be a number.");
                    }
                }
                case NOT -> {
                    if (eval(operand) instanceof Boolean b) {
                        return !b;
                    } else {
                        throw new LangError(line, "Operand of '!' must be a boolean.");
                    }
                }
                default -> throw new LangError(line, "Unknown Unary.");
            }
        }
        if (e instanceof Expr.Call(String name, List<Expr> args, int line)) {
            BuiltIns.BuiltIn fn = BuiltIns.Table.get(name);
            if (fn == null) {
                throw new LangError(line, "Unknown function '" + name + "'.");
            }
            if (args.size() != fn.argCount()) {
                throw new LangError(line, name + "() expects " + fn.argCount() + " argument(s) but only got " + args.size() + ".");
            }
            List<Object> values = new ArrayList<>();
            for (Expr arg : args) {
                values.add(eval(arg));
            }
            return fn.body().call(values, line);
        }

        // Fallback: binary expression
        assert e instanceof Expr.Binary;
        Object l = eval(((Expr.Binary) e).left());
        Object r = eval(((Expr.Binary) e).right());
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
}