import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// ---------------------------------------------------------------
// Lexer: characters -> tokens
// ---------------------------------------------------------------
class Lexer {
    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();;

    static {
        KEYWORDS.put("let", TokenType.LET);
        KEYWORDS.put("display", TokenType.DISPLAY);
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("elif", TokenType.ELIF);
        KEYWORDS.put("and", TokenType.AND);
        KEYWORDS.put("or", TokenType.OR);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("true", TokenType.TRUE);
        KEYWORDS.put("false", TokenType.FALSE);
    }

    private final String src;
    private int pos = 0;
    private int line = 1;

    Lexer(String src) {
        this.src = src;
    }

    List<Token> tokenize() {
        List<Token> tokens = new ArrayList<>();

        while (pos < src.length()) {
            char c = src.charAt(pos);

            // If character is line return, increase line number and character position
            if (c == '\n') {
                line++;
                pos++;
            }
            // If character is whitespace, increase character position
            else if (Character.isWhitespace(c)) {
                pos++;
            }
            // If character is a digit
            else if (Character.isDigit(c)) {
                // Take starting position of number
                int start = pos;
                // Advance position till we find the next non number character or reach end of file
                while (pos < src.length() && (Character.isDigit(src.charAt(pos)) || src.charAt(pos) == '.')) {
                    pos++;
                }
                // Create new token, type = NUMBER, string = the found number, line = current line number
                tokens.add(new Token(TokenType.NUMBER, src.substring(start, pos), line));
            }
            // If character is a letter or underscore
            else if (Character.isLetter(c) || c == '_') {
                // Take starting position of letter
                int start = pos;
                // Advance position till we find the next character that is not a letter, number, or underscore, or we reach the end of the file
                while (pos < src.length() && (Character.isLetterOrDigit(src.charAt(pos)) || src.charAt(pos) == '_')) {
                    pos++;
                }
                // Extract found word into substring
                String word = src.substring(start, pos);
                // Check if found word is a known KEYWORD (LET, DISPLAY, etc.) Return IDENTIFIER if not a known KEYWORD
                TokenType type = KEYWORDS.getOrDefault(word.toLowerCase(), TokenType.IDENTIFIER);
                // Create new token, type = KEYWORD/IDENTIFIER, string = the found word, line = current line number
                tokens.add(new Token(type, word, line));
            }
            // If there is a comment in the code
            else if (c == '/' && src.charAt(pos + 1) == '/') {
                // Move to start of the comment
                pos = pos + 2;
                // Take starting position of comment
                int start = pos;
                // Advance position till we find the next line return, or we reach the end of the file. You can't have any code after a comment, so we just look for the line return
                while (pos < src.length() && (src.charAt(pos) != '\n')) {
                    pos++;
                }
                // Extract found comment into substring
                String comment = src.substring(start, pos - 1);
                // Create new token, type = COMMENT, string = the found comment, line = current line number
                tokens.add(new Token(TokenType.COMMENT, comment, line));
            }
            // If character is a Str
            else if (c == '"') {
                // Move to start of the Str
                pos++;
                // Take starting position of Str
                int start = pos;
                // Advance position till we find the next quotation mark, or we reach the end of the line.
                while (pos < src.length() && (src.charAt(pos) != '"')) {
                    pos++;
                }
                if (src.charAt(pos) != '"') {
                    throw new LangError(line, "Missing quotation mark at end of string.");
                } else {
                    tokens.add(new Token(TokenType.STRING, src.substring(start, pos), line));
                    pos++;
                }
            }
            // If character is a special character
            else {
                // Match character to known token types
                String str = String.valueOf(c);
                TokenType type = switch (c) {
                    case '=' -> {
                        if (src.charAt(pos + 1) == '=') {
                            str = src.substring(pos, pos + 1);
                            pos++;
                            yield TokenType.EQUALTO;
                        }
                        yield TokenType.EQUALS;
                    }
                    case '<' -> {
                        if (src.charAt(pos + 1) ==  '=') {
                            str = src.substring(pos, pos + 1);
                            pos++;
                            yield TokenType.LEQUAL;
                        }
                        yield TokenType.LESS;
                    }
                    case '>' -> {
                        if (src.charAt(pos + 1) == '=') {
                            str = src.substring(pos, pos + 1);
                            pos++;
                            yield TokenType.GEQUAL;
                        }
                        yield TokenType.GREATER;
                    }
                    case '!' -> {
                        if (src.charAt(pos + 1) == '=') {
                            str = src.substring(pos, pos + 1);
                            pos++;
                            yield TokenType.NEQUALTO;
                        }
                        yield TokenType.NOT;
                    }
                    case '&' -> {
                        if (src.charAt(pos + 1) == '&') {
                            str = src.substring(pos, pos + 1);
                            pos++;
                            yield TokenType.AND;
                        }
                        throw new LangError(line, "Unexpected character '" + c + "'.");
                    }
                    case '|' -> {
                        if (src.charAt(pos + 1) == '|') {
                            str = src.substring(pos, pos + 1);
                            pos++;
                            yield TokenType.OR;
                        }
                        throw new LangError(line, "Unexpected character '" + c + "'.");
                    }
                    case '+' -> TokenType.PLUS;
                    case '-' -> TokenType.MINUS;
                    case '*' -> TokenType.STAR;
                    case '/' -> TokenType.SLASH;
                    case '%' -> TokenType.PERCENT;
                    case '(' -> TokenType.LPAREN;
                    case '{' -> TokenType.LBRACKET;
                    case ')' -> TokenType.RPAREN;
                    case '}' -> TokenType.RBRACKET;
                    case '^' -> TokenType.CARROT;
                    case ';' -> TokenType.SEMICOLON;
                    case ',' -> TokenType.COMMA;
                    // Throw error if character is not a known token type
                    default -> throw new LangError(line, "Unexpected character '" + c + "'.");
                };
                // Create new token, type = known token type, string = the character, line = the current line
                tokens.add(new Token(type, str, line));
                // Advance to next character
                pos++;
            }
        }
        // Once we reach the end of the file, add a token to signify
        tokens.add(new Token(TokenType.EOF, "", line));
        return tokens;
    }
}