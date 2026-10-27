import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import java.util.*;

public class MiniLang {
    // ---------------------------------------------------------------
    // Entry point
    // ---------------------------------------------------------------
    static void main(String[] args) throws Exception {
//        Scanner kb = new Scanner(System.in);
//        System.out.printf("Path to MiniLang compatible file: ");
//        String path = kb.nextLine();
        String path = "C:\\Users\\DSJM\\IdeaProjects\\CSC 220 Project - MiniLang Interpreter\\testfile.txt";
        String source = Files.readString(Path.of(path));

        try {
            // Turn file into list of tokens
            List<Token> tokens = new Lexer(source).tokenize();
            // Comment / Uncomment enable or diable debugging the lexer:
            // tokens.forEach(System.out::println);

            List<Stmt> program = new Parser(tokens).parse();
            // Uncomment to debug the parser:
            // program.forEach(System.out::println);

            new Interpreter().run(program);

        } catch (LangError err) {
            System.err.println(err.getMessage());
            System.exit(1);
        }
    }
}

