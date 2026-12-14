package app;

import java.util.InputMismatchException;
import java.util.Scanner;

public class InputHelper {
    private final Scanner scanner;

    private static final String RED = "\u001B[1;31m";
    private static final String RESET = "\u001B[0m";

    public InputHelper() {
        this.scanner = new Scanner(System.in);
    }

    public int readInt(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt + " (" + min + "-" + max + "): ");
            try {
                int value = scanner.nextInt();
                if (value < min || value > max) {
                    System.out.println(RED + "Ошибка: неверное значение. Допустимо от " + min + " до " + max + RESET);
                    continue;
                }
                return value;
            } catch (InputMismatchException e) {
                System.out.println(RED + "Ошибка: неверное значение. Нужно ввести целое число" + RESET);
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
                    System.out.println(RED + "Ошибка: неверное значение. Допустимо от " + min + " до " + max + RESET);
                    continue;
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println(RED + "Ошибка: неверное значение. Нужно ввести число (например, 75.5)" + RESET);
            }
        }
    }
}