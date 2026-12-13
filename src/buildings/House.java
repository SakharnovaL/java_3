package buildings;

import java.util.List;
import java.util.ArrayList;
import passengers.*;
import lifts.Lift;

public class House {
    private final int total_floors;                                                                                     //сколько всего этажей
    private final List<Floor> floors;                                                                                   //список всех этажей
    private final int total_lifts;                                                                                      //сколько всего лифтов
    private final List<Lift> lifts;
    private final float lift_capacity;

    public House(int total_floors, int total_lifts, float lift_capacity){                                                                    //конструктор
        this.total_floors = total_floors;
        this.total_lifts = total_lifts;
        this.floors = new ArrayList<>(total_floors);
        this.lifts = new ArrayList<>(total_lifts);
        this.lift_capacity = lift_capacity;

        for (int i = 1; i < total_floors + 1; i++){                                                                     //заполняем список номерами наших этажей
            floors.add(new Floor(i));
        }
        for (int i = 1; i < total_lifts + 1; i++) {
            lifts.add(new Lift(i, this, lift_capacity, 1));
        }
    }

    public Floor get_floor(int floor_number){                                                                           //возвращаем номер этажа, чтоб лифт мог нормально к нему обратится
        if(floor_number < 1 || floor_number > total_floors){
            throw new IllegalArgumentException("этажа с номером " + floor_number + " не существует");
        }
        return floors.get(floor_number - 1);                                                                            //-1, тк нумерация в списке идет с 0
    }

    public void add_passenger(Passenger passenger){                                                                     //эта функция нужна, чтоб дальше, когда у нас будут рандомно создаваться люди, генератор не понимал как у нас хранятся люди на этажах. он просто передает эту заботу House
        Floor start_floor = get_floor(passenger.get_start_floor());
        start_floor.add_passenger(passenger);
    }
    //геттеры
    public int get_total_floors(){
        return total_floors;
    }

    public int get_total_lifts(){
        return total_lifts;
    }

    public List<Lift> get_lifts(){
        return lifts;
    }

    public float get_lift_capacity() { return lift_capacity; }

    public void print_house() {
        System.out.println("\n" + "=".repeat(60));
        System.out.println("СОСТОЯНИЕ ЭТАЖЕЙ (ожидающие пассажиры)");
        System.out.println("=".repeat(60));
        System.out.printf("Всего этажей: %d | Всего лифтов: %d%n", total_floors, total_lifts);
        System.out.println("-".repeat(60));

        boolean any_waiting = false;
        for (Floor f : floors) {
            //печатаем только те этажи, где кто-то есть
            if (f.wait_up() || f.wait_down()) {
                f.print_floor();
                any_waiting = true;
            }
        }

        if (!any_waiting) {
            System.out.println("  Все этажи пусты. Все пассажиры развезены!");
        }
        System.out.println("=".repeat(60) + "\n");
    }

    public void print_report(List<Passenger> all_passengers) {
        System.out.println("\n=============================================");
        System.out.println("              ИТОГОВЫЙ ОТЧЕТ");
        System.out.println("=============================================");

        if (all_passengers.isEmpty()) {
            System.out.println("Пассажиры не генерировались.");
            return;
        }

        int total = all_passengers.size();
        int delivered = 0;
        int in_progress = 0;
        int waiting = 0;

        long sum_wait = 0;
        long sum_travel = 0;
        long max_wait = 0;

        for (Passenger p : all_passengers) {
            if (p.get_arrive_time() != 0) {
                // Доехал до места
                delivered++;
                long w = p.get_wait_time_mils();
                long t = p.get_travel_time_mils();
                sum_wait += w;
                sum_travel += t;
                if (w > max_wait) max_wait = w;
            } else if (p.get_board_time() != 0) {
                // Сейчас едет в лифте
                in_progress++;
            } else {
                // Всё ещё ждет лифт на этаже
                waiting++;
            }
        }

        System.out.println("Всего создано пассажиров: " + total);
        System.out.println("Успешно доехали:         " + delivered);
        System.out.println("Едут сейчас:       " + in_progress);
        System.out.println("Ждут лифт:" + waiting);

        System.out.println("\nСТАТИСТИКА ВРЕМЕНИ");
        if (delivered > 0) {
            System.out.println("Среднее время ожидания лифта: " + (sum_wait / delivered) + " мс");
            System.out.println("Максимальное время ожидания:  " + max_wait + " мс");
            System.out.println("Среднее время в пути:         " + (sum_travel / delivered) + " мс");
        } else {
            System.out.println("Никто еще не доехал, статистики по времени нет :(");
        }

        System.out.println("\nСОСТОЯНИЕ ЛИФТОВ");
        for (Lift l : lifts) {
            System.out.println("Лифт " + l.get_id()
                    + " | Этаж: " + l.get_current_floor()
                    + " | Направление: " + l.get_direction()
                    + " | Внутри: " + l.get_passenger_count() + " чел."
                    + " | Вес: " + l.get_current_weight() + " / " + lift_capacity + " кг");
        }
        System.out.println("=============================================\n");
    }
}
