final class BuiltInFunctions {
    private BuiltInFunctions() {}

    static double abs(double value) {
        return Math.abs(value);
    }

    static double sqrt(double value) {
        if (value < 0) {
            throw new LangError(0, "Cannot take the square root of a negative number.");
        }
        return Math.sqrt(value);
    }

    static double min(double left, double right) {
        return Math.min(left, right);
    }

    static double max(double left, double right) {
        return Math.max(left, right);
    }

    static double pow(double base, int exponent) {
        return Math.pow(base, exponent);
    }

    static double factorial(int value) {
        if (value < 0) {
            throw new LangError(0, "Factorial requires a non-negative integer.");
        }

        double result = 1.0;
        for (int i = 2; i <= value; i++) {
            result *= i;
        }
        return result;
    }
}
