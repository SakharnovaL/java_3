package app;
import passengers.*;
import buildings.*;
import lifts.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main{
    public static void main(String[] args) throws InterruptedException{
        //надо параметры пассажиров принимать с клавиатуры и спрашиввать сколько домов, и сколько секунд генерить пассажиров (или сделать прием данных по типу 25 s, 52 min и тд)

        InputHelper input = new InputHelper();

        System.out.println("=== НАСТРОЙКА СИМУЛЯЦИИ ЛИФТОВ ===");
        int floors = input.readInt("Количество этажей", 2, 50);
        int lifts_count = input.readInt("Количество лифтов", 1, 10);
        float capacity = input.readFloat("Грузоподъёмность каждого лифта (кг)", 50f, 2000f);

        System.out.println("\n--- Параметры потока вызовов ---");
        int min_delay = input.readInt("Мин. интервал между вызовами (мс)", 50, 10_000);
        int max_delay = input.readInt("Макс. интервал между вызовами (мс)", min_delay, 30_000);

        System.out.println("\n=== ЗАПУСК СИМУЛЯЦИИ ===\n");
        System.out.println("Этажей: " + floors + " | Лифтов: " + lifts_count + " | Грузоподъемность: " + capacity + " кг");
        System.out.println("Интервалы вызовов: " + min_delay + " - " + max_delay + " мс");
        System.out.println("=".repeat(50) + "\n");
        //вес пассажиров
        float min_weight = 50f;
        float max_weight = 120f;

        //дом: 12 этажей, 3 лифта, 250 кг
        //House house = new House(12, 3, 250f);

        House house = new House(floors, lifts_count, capacity);

        //генератор: интервал 500-2500 мс, вес 50-120 кг
        PassengerGenerator gen = new PassengerGenerator(house, min_delay, max_delay, min_weight, max_weight);;
        Thread genThread = new Thread(gen, "Generator");

        //диспетчер
        Dispatcher dispatcher = new Dispatcher(house);
        Thread dispThread = new Thread(dispatcher, "Dispatcher");

        //лифты
        List<Thread> liftThreads = new ArrayList<>();
        for (Lift l : house.get_lifts()) {
            Thread t = new Thread(l, "Lift-" + l.get_id());
            liftThreads.add(t);
        }

        //старт
        dispThread.start();
        for (Thread t : liftThreads) t.start();
        genThread.start();

        System.out.println("\n" + "=".repeat(60));
        System.out.println("\u001B[1;31m"); // жирный красный
        System.out.println("ВНИМАНИЕ! СИМУЛЯЦИЯ РАБОТАЕТ БЕСКОНЕЧНО ДОЛГО.");
        System.out.println("ДЛЯ ОСТАНОВКИ НАЖМИТЕ ENTER.");
        System.out.println("\u001B[0m"); // сброс цвета
        System.out.println("=".repeat(60) + "\n");

        System.out.println("\u001B[1;31m>>> НАЖМИТЕ ENTER ДЛЯ ОСТАНОВКИ СИМУЛЯЦИИ <<<\u001B[0m\n");
        Scanner stopScanner = new Scanner(System.in);
        stopScanner.nextLine();

        //симуляция 20 секунд
        //Thread.sleep(20_000);

        System.out.println("\n" + "=".repeat(50));
        System.out.println("ОСТАНОВКА СИМУЛЯЦИИ");
        System.out.println("=".repeat(50) + "\n");
        //остановка
        gen.stop();
        genThread.interrupt();
        genThread.join();

        dispatcher.stop();
        dispThread.interrupt();
        dispThread.join();

        for (Lift l : house.get_lifts()) l.stop();
        for (Thread t : liftThreads) t.interrupt();
        for (Thread t : liftThreads) t.join();

        //итог
        house.print_house(); //выводим очереди на этажах (кто не уехал)

        //получаем список всех пассажиров из генератора и передаем в дом для отчета
        List<Passenger> all_passengers = gen.get_all_passengers();
        house.print_report(all_passengers);
    }
}