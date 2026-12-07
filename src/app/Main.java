package app;
import passengers.*;
import buildings.*;

public class Main{
    public static void main(String[] args)throws InterruptedException{
        //надо параметры пассажиров принимать с клавиатуры и спрашиввать сколько домов, и сколько секунд генерить пассажиров (или сделать прием данных по типу 25 s, 52 min и тд)
        House house = new House(12, 3);
        PassengerGenerator generator = new PassengerGenerator(house, 500, 2500, 50, 248);
        Thread generation_thread = new Thread(generator);
        generation_thread.start();
        Thread.sleep(20000);
        generator.stop();
        generation_thread.interrupt();
        generation_thread.join();
        house.print_house();
    }
}