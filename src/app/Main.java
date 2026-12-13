package app;
import passengers.*;
import buildings.*;
import lifts.*;

import java.util.ArrayList;
import java.util.List;

public class Main{
    public static void main(String[] args) throws InterruptedException{
        //надо параметры пассажиров принимать с клавиатуры и спрашиввать сколько домов, и сколько секунд генерить пассажиров (или сделать прием данных по типу 25 s, 52 min и тд)
        //дом: 12 этажей, 3 лифта, 250 кг
        House house = new House(12, 3, 250f);

        //генератор: интервал 500-2500 мс, вес 50-120 кг
        PassengerGenerator gen = new PassengerGenerator(house, 500, 2500, 50f, 120f);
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

        //симуляция 20 секунд
        Thread.sleep(20_000);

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
        System.out.println("\n=== ИТОГ ===");
        for (Lift l : house.get_lifts()) {
            System.out.println("Lift " + l.get_id()
                    + ": этаж " + l.get_current_floor()
                    + ", пассажиров " + l.get_passenger_count()
                    + ", вес " + l.get_current_weight());
        }
        house.print_house();
    }
}