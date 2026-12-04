// ---------------------------------------------------------------
// Entry point
// ---------------------------------------------------------------
public static void main(String[] args) throws Exception {
//        Scanner kb = new Scanner(System.in);
//        System.out.printf("Path to MiniLang compatible file: ");
//        Str path = kb.nextLine();
//    String path = args.length > 0 ? args[0] : "program.txt";
//    String source = Files.readString(Path.of(path));
    String path = "C:\\Users\\DSJM\\IdeaProjects\\CSC 220 Project - MiniLang Interpreter\\MiniLang test file.txt";
    String source = Files.readString(Path.of(path));

    try {
        // Turn file into list of tokens
        List<Token> tokens = new Lexer(source).tokenize();
        // Comment / Uncomment enable or diable debugging the lexer:
//             tokens.forEach(System.out::println);

        List<Stmt> program = new Parser(tokens).parse();
        // Uncomment to debug the parser:
//             program.forEach(System.out::println);

        new Interpreter().run(program);

    } catch (LangError err) {
        System.err.println(err.getMessage());
        System.exit(1);
    }
}