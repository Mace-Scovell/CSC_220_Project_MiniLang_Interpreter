import java.math.BigInteger;
import java.util.*;

public class BuiltIns {
    interface BuiltInFunctions {
        Object call(List<Object> args, int line);
    }

    record BuiltIn(int argCount, BuiltInFunctions body) {
    }

    static final HashMap<String, BuiltIn> Table = new HashMap<>();

    private static void register(String name, int argCount, BuiltInFunctions body) {
        Table.put(name, new BuiltIn(argCount, body));
    }

    private static double num(Object v, String fn, int line) {
        if (v instanceof Double d) {
            return d;
        }
        throw new LangError(line, fn + "() expects numbers for args.");
    }



    static {
        register("abs", 1, (arguments, line) -> Math.abs(num(arguments.getFirst(), "abs", line)));
        register("min", 2, (arguments, line) -> Math.min(num(arguments.getFirst(), "min", line), num(arguments.getLast(), "min", line)));
        register("max", 2, (arguments, line) -> Math.max(num(arguments.getFirst(), "max", line), num(arguments.getLast(), "max", line)));
        register("sqrt", 1, (arguments, line) -> {
           double v = num(arguments.getFirst(), "sqrt", line);
           if (v < 0) {
               throw new LangError(line, "Cannot square root a negative number.");
           }
           return Math.sqrt(v);
        });
        register("fact", 1, (arguments, line) -> {
            int fact = (int) num(arguments.getFirst(), "fact", line);
            if (fact < 0) {
                throw new LangError(line, "Cannot calculate factorial of a negative number.");
            }
            double res = 1;
            for (int i = 2; i <= fact; i++) {
                res *= i;
            }
            return res;
        });
    }

    static BuiltIn lookUp(String name) {
        return Table.get(name);
    }
}
