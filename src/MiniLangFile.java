import java.io.File;
import java.io.FileNotFoundException;
import java.util.Scanner;
import java.util.logging.ErrorManager;

public class MiniLangFile {
    private File myFile;
    private Scanner myReader;

    public MiniLangFile(String fileName) {
        /* Confirm that input file is of acceptable type. */
        if (fileName.endsWith(".txt")) {
            /* Try to open input file. */
            try {
                myFile = new File(fileName);
                myReader = new Scanner(myFile);
            }
            /* Catch exceptions and log error if file can't be found. */
            catch (FileNotFoundException e) {
                ErrorManager log = new ErrorManager();
                log.error("An error occurred: ", e, 1);
            }
        } else {
            /* Kindly inform user that this is not an acceptable file. */
            System.out.println("This is not an acceptable file type, MiniLang only accepts .txt files");
            System.exit(0);
        }
    }

    public String readLine() {
        if (!myReader.hasNext()) {
            return null;
        }
        return myReader.nextLine();
    }

    public Boolean hasNextLine() {
        return myReader.hasNextLine();
    }
}
