package passengers;

import buildings.House;
import java.util.concurrent.ThreadLocalRandom;
import java.util.ArrayList;
import java.util.List;

public class PassengerGenerator implements Runnable{
    //параметры задаваемые пользователем
    private final House house;                                                                                          //дом, в котором будем генерить людей
    private final int min_delay_ms;                                                                                     //минимальное количество милисекунд, которые могу пройти между вызовами лифта на этаж
    private final int max_delay_ms;                                                                                     //максимальное количество милисекунд, которые могу пройти между вызовами лифта на этаж
    private final float min_weight;                                                                                     //минимальный вес пассажира
    private final float max_weight;                                                                                     //максимальный вес пассажира
    //параметры, которые в начале будут одинаковыми для всех
    private int passenger_counter = 1;                                                                                  //генератор id пассажиров
    private volatile boolean is_run = true;                                                                             //флаг для остановки генератора

    private final List<Passenger> all_passengers = new ArrayList<>();                                                   //список всех созданных пассажиров для отчета

    public PassengerGenerator (House house, int min_delay_ms, int max_delay_ms, float min_weight, float max_weight){     //конструктор
        this.house = house;
        this.min_delay_ms = min_delay_ms;
        this.max_delay_ms = max_delay_ms;
        this.min_weight = min_weight;
        this.max_weight = max_weight;
    }

    @Override
    public void run(){                                                                                                  //реализуем метод run интерфейса Runnable. по факту объясняем потоку, что ему предстоит сделать
        ThreadLocalRandom random = ThreadLocalRandom.current();                                                         //рандомим в поток, который к нам обратился. не используем просто Random, тк он работает медленее с несколькими потоками
        int total_floors = house.get_total_floors();                                                                    //получаем сколько всего этажей в нашем доме
        while (is_run && !Thread.currentThread().isInterrupted()){                                                      //пока не остановили генерацию и поток не получил системный сигнал о закрытии (закрыли программу)
            try {
                int start_floor = random.nextInt(1, total_floors + 1);                                     //рандомим этаж, на котором изначально стоит человек
                int final_floor;
                while(true){                                                                                            //генерим целевой этаж до момента, пока он не будет отличатся от стартового
                    final_floor = random.nextInt(1, total_floors + 1);
                    if(final_floor != start_floor){
                        break;
                    }
                }
                float weight = Math.round((min_weight + random.nextFloat() * (max_weight - min_weight)) * 10.0f) / 10.0f;//random.nextFloat() выдает случайное число от 0.0 до 1.0, потом проводим математические махинации и получаем число в пределах нашего разброса весов. 10.0f красивое округление до одного знака после запятой. и я считаю, это строчка полное свинство, можно было на 1 знак меньше быть, чтоб комментарии красиво выглядели
                Passenger passenger = new Passenger(passenger_counter++, weight, start_floor, final_floor);             //создали человека с только что нагенерированными параметрами


                //сохраняем пассажира в список
                synchronized (all_passengers) { all_passengers.add(passenger); }

                house.add_passenger(passenger);                                                                         //добавили бро в дом

                //может только для отладки и потом надо будет удалить
                passenger.print_passenger();                                                                            //выводим информацию о только что созданном человеке
                int sllep_time = random.nextInt(min_delay_ms, max_delay_ms + 1);                                 //рандом время ожидания, через которое снова вызовется генератор
                Thread.sleep(sllep_time);
            }
            catch (InterruptedException e){                                                                             //если прерываем поток, когда он спит
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    public void stop(){                                                                                                 //стопаем генератор из main
        is_run = false;
    }

    //геттер для получения списка
    public List<Passenger> get_all_passengers() {
        synchronized (all_passengers) {
            return new ArrayList<>(all_passengers);
        }
    }
}