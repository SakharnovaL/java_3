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

    public House(int total_floors, int total_lifts){                                                                    //конструктор
        this.total_floors = total_floors;
        this.total_lifts = total_lifts;
        this.floors = new ArrayList<>(total_floors);
        this.lifts = new ArrayList<>(total_lifts);
        for (int i = 1; i < total_floors + 1; i++){                                                                     //заполняем список номерами наших этажей
            floors.add(new Floor(i));
        }
        //НАДО ПЕРЕДЕЛАТЬ
        for(int i = 1; i < total_lifts + 1; i++){                                                                       //заполняем список с лифтами
            lifts.add(new Lift());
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

    public void print_house(){                                                                                          //красивый вывод
        System.out.println("всего этажей в доме: " + total_floors + ", всего лифтов в доме: " + total_lifts);
        System.out.println("состояние каждого этажа");
        for(Floor f : floors){
            f.print_floor();
        }
    }
}
