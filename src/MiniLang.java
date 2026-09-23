import java.util.Scanner;

public class MiniLang {
    public static void main(String[] args) {
        Scanner kb = new Scanner(System.in);
        System.out.printf("Path to MiniLang compatible file: ");
        MiniLangFile file = new MiniLangFile(kb.nextLine());
        System.out.printf("Here is the contents of the MiniLang file: \n");
        while (file.hasNextLine()) {
            System.out.println(file.readLine());
        }
    }
}
