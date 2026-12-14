package app;

import java.util.InputMismatchException;
import java.util.Scanner;

public class InputHelper {
    private final Scanner scanner;

    public InputHelper() {
        this.scanner = new Scanner(System.in);
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " (" + min + "-" + max + "): ");
            try {
                int value = scanner.nextInt();
                if (value < min || value > max) {
                    System.out.println("Значение должно быть от " + min + " до " + max);
                    continue;
                }
                return value;
            } catch (InputMismatchException e) {
                System.out.println("Нужно ввести целое число");
                scanner.nextLine(); // очистить некорректный ввод
            }
        }
    }

    public float readFloat(String prompt, float min, float max) {
        while (true) {
            System.out.print(prompt + " (" + min + "-" + max + "): ");
            try {
                String line = scanner.next().replace(',', '.');
                float value = Float.parseFloat(line);
                if (value < min || value > max) {
                    System.out.println("Значение должно быть от " + min + " до " + max);
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Нужно ввести число (например, 75.5)");
            }
        }
    }
}