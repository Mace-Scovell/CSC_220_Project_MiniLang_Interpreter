import java.util.*;

public class Environment {
    private final Map<String, Object> values = new HashMap<>();
    private final Environment parent;

    Environment(Environment parent) {
        this.parent = parent;
    }

    void define(String name, Object value, int line) {
        if (isDeclaredAnywhere(name)) {
            throw new LangError(line, "Variable '" + name + "' is already declared.");
        }
        values.put(name, value);
    }

    Object get(String name, int line) {
        if (values.containsKey(name)) {
            return values.get(name);
        } else if (parent != null) {
            return parent.get(name, line);
        } else {
            throw new LangError(line, "Undeclared variable '" + name + "'.");
        }
    }

    void assign(String name, Object value, int line) {
        if (values.containsKey(name)) {
            values.put(name, value);
        } else if (parent != null) {
            parent.assign(name, value, line);
        } else {
            throw new LangError(line, "Cannot assign to undeclared variable '" + name + "'. Initialize variable with 'let' first.");
        }
    }

    boolean isDeclaredAnywhere(String name) {
        if (values.containsKey(name)) {
            return true;
        } else if (parent != null) {
            return parent.isDeclaredAnywhere(name);
        }
        return false;
    }
}
