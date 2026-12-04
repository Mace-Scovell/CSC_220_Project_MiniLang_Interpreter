import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Runs the interpreter against three test files. Change the paths in the
 * constants below if your files live somewhere else.
 *
 *   PASS_PROGRAM_FILE   a program that must run and print exactly the contents of PASS_EXPECTED_FILE
 *   PASS_EXPECTED_FILE  the expected output
 *   ERROR_CASES_FILE    many tiny programs that must each fail with a clean error message
 *
 * Each error case starts with a header line:   ### <line number> | <keyword>
 * The case passes if the output contains "[line <line number>]", contains the keyword
 * (case-insensitive), and does not contain a Java stack trace.
 *
 * Usage (from the project folder):
 *   javac src/*.java
 *   java -cp src TestRunner
 */
public class TestRunner {

    record ErrorCase(int caseNumber, int expectedLineNumber, String expectedKeyword, String programText) {}

    // Hard-coded test file locations (relative to the folder you run the command from)
    private static final Path PASS_PROGRAM_FILE = Path.of("C:\\Users\\DSJM\\IdeaProjects\\CSC 220 Project - MiniLang Interpreter\\tests\\all_pass.txt");
    private static final Path PASS_EXPECTED_FILE = Path.of("C:\\Users\\DSJM\\IdeaProjects\\CSC 220 Project - MiniLang Interpreter\\tests\\all_pass_expected.txt");
    private static final Path ERROR_CASES_FILE = Path.of("C:\\Users\\DSJM\\IdeaProjects\\CSC 220 Project - MiniLang Interpreter\\tests\\error_cases.txt");

    private static final int TIMEOUT_SECONDS = 10;
    private static int passedCount = 0;
    private static int failedCount = 0;

    public static void main(String[] args) throws Exception {
        runSuccessTest();
        runErrorTests();

        System.out.println();
        System.out.println("Passed: " + passedCount + "   Failed: " + failedCount);
        if (failedCount > 0) System.exit(1);
    }

    // ---------------------------------------------------------------
    // The program that should succeed
    // ---------------------------------------------------------------
    private static void runSuccessTest() throws Exception {
        String expectedOutput = normalize(Files.readString(PASS_EXPECTED_FILE));
        String actualOutput = normalize(runProgramFile(PASS_PROGRAM_FILE));

        if (expectedOutput.equals(actualOutput)) {
            passedCount++;
            System.out.println("PASS  " + PASS_PROGRAM_FILE);
            return;
        }

        failedCount++;
        System.out.println("FAIL  " + PASS_PROGRAM_FILE);

        String[] expectedLines = expectedOutput.split("\n", -1);
        String[] actualLines = actualOutput.split("\n", -1);
        int lineCount = Math.max(expectedLines.length, actualLines.length);

        for (int index = 0; index < lineCount; index++) {
            String expectedLine = index < expectedLines.length ? expectedLines[index] : "<missing>";
            String actualLine = index < actualLines.length ? actualLines[index] : "<missing>";
            if (!expectedLine.equals(actualLine)) {
                System.out.println("        first difference at output line " + (index + 1));
                System.out.println("        expected: " + expectedLine);
                System.out.println("        actual:   " + actualLine);
                break;
            }
        }
    }

    // ---------------------------------------------------------------
    // The programs that should fail with a clean error
    // ---------------------------------------------------------------
    private static void runErrorTests() throws Exception {
        List<ErrorCase> errorCases = loadErrorCases(ERROR_CASES_FILE);

        for (ErrorCase errorCase : errorCases) {
            Path programFile = Files.createTempFile("interpreter-case-", ".txt");
            String output;
            try {
                Files.writeString(programFile, errorCase.programText());
                output = runProgramFile(programFile);
            } finally {
                Files.deleteIfExists(programFile);
            }

            List<String> problems = findProblems(errorCase, output);
            String shortProgram = errorCase.programText().replace("\n", " \\n ");

            if (problems.isEmpty()) {
                passedCount++;
                System.out.println("PASS  error case " + errorCase.caseNumber() + ": " + shortProgram);
            } else {
                failedCount++;
                System.out.println("FAIL  error case " + errorCase.caseNumber() + ": " + shortProgram);
                for (String problem : problems) System.out.println("        " + problem);
                System.out.println("        output was: " + normalize(output).replace("\n", " | "));
            }
        }
    }

    private static List<String> findProblems(ErrorCase errorCase, String output) {
        List<String> problems = new ArrayList<>();
        String lowercaseOutput = output.toLowerCase();

        if (output.startsWith("TIMEOUT")) {
            problems.add("program did not finish within " + TIMEOUT_SECONDS + " seconds");
            return problems;
        }
        if (!lowercaseOutput.contains("[line " + errorCase.expectedLineNumber() + "]")) {
            problems.add("expected an error on line " + errorCase.expectedLineNumber());
        }
        if (!lowercaseOutput.contains(errorCase.expectedKeyword().toLowerCase())) {
            problems.add("expected the message to mention '" + errorCase.expectedKeyword() + "'");
        }
        if (lowercaseOutput.contains("exception") || lowercaseOutput.contains("\tat ")) {
            problems.add("a Java stack trace leaked out instead of a clean error");
        }
        return problems;
    }

    private static List<ErrorCase> loadErrorCases(Path errorCasesFile) throws Exception {
        List<ErrorCase> errorCases = new ArrayList<>();
        List<String> bodyLines = null;
        int expectedLineNumber = 0;
        String expectedKeyword = "";

        for (String fileLine : Files.readAllLines(errorCasesFile)) {
            if (fileLine.startsWith("### ")) {
                if (bodyLines != null) {
                    errorCases.add(finishCase(errorCases.size() + 1, expectedLineNumber, expectedKeyword, bodyLines));
                }
                String[] headerParts = fileLine.substring(4).split("\\|");
                expectedLineNumber = Integer.parseInt(headerParts[0].trim());
                expectedKeyword = headerParts[1].trim();
                bodyLines = new ArrayList<>();
            } else if (bodyLines != null) {
                bodyLines.add(fileLine);
            }
        }
        if (bodyLines != null) {
            errorCases.add(finishCase(errorCases.size() + 1, expectedLineNumber, expectedKeyword, bodyLines));
        }
        return errorCases;
    }

    // Removes blank lines at the end of a case, so the separator between cases
    // doesn't change which line the end of the file is on.
    private static ErrorCase finishCase(int caseNumber, int expectedLineNumber, String expectedKeyword, List<String> bodyLines) {
        int endIndex = bodyLines.size();
        while (endIndex > 0 && bodyLines.get(endIndex - 1).isBlank()) endIndex--;
        String programText = String.join("\n", bodyLines.subList(0, endIndex));
        return new ErrorCase(caseNumber, expectedLineNumber, expectedKeyword, programText);
    }

    // ---------------------------------------------------------------
    // Running the interpreter as a separate process
    // ---------------------------------------------------------------
    // Output goes to a temporary file so that a program with an infinite loop
    // can't block this runner; it is killed after TIMEOUT_SECONDS instead.
    private static String runProgramFile(Path programFile) throws Exception {
        Path outputFile = Files.createTempFile("interpreter-output-", ".txt");
        try {
            String javaCommand = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            ProcessBuilder processBuilder = new ProcessBuilder(
                    javaCommand, "-cp", System.getProperty("java.class.path"), "Main", programFile.toString());
            processBuilder.redirectErrorStream(true);
            processBuilder.redirectOutput(outputFile.toFile());

            Process process = processBuilder.start();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                return "TIMEOUT";
            }
            return Files.readString(outputFile);
        } finally {
            Files.deleteIfExists(outputFile);
        }
    }

    // Makes Windows and Unix line endings compare equal, and ignores trailing whitespace at the very end.
    private static String normalize(String text) {
        return text.replace("\r\n", "\n").stripTrailing();
    }
}