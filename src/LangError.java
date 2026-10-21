// ---------------------------------------------------------------
// Errors
// ---------------------------------------------------------------
class LangError extends RuntimeException {
    LangError(int line, String message) {
        super("[line " + line + "] Error: " + message);
    }
}