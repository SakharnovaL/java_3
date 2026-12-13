package buildings;
import models.Direction;
import passengers.Passenger;

import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Floor{
    private final int number;                                                                   //номер этажа
    private final Queue<Passenger> up_queue = new ConcurrentLinkedQueue<>();                    //очередь для чубриков, которым надо наверх. используем именно очередь, потому что она быстрее и правильнее работает с потоками, чем те же списки
    private final Queue<Passenger> down_queue = new ConcurrentLinkedQueue<>();                  //очередь для чубриков, которым надо вниз

    public Floor(int num){                                                                      //конструктор
        number = num;
    }

    public void add_passenger(Passenger passenger){                                             //функция, которая добавляет пассажира в нужную очередь
        if (passenger.get_direction() == Direction.UP){
            up_queue.offer(passenger);                                                          //используем offer, потому что он безопасно добавляет пассажира в конец очереди в отличии от add, который может и ошибку каку-то сделать
        }
        else if (passenger.get_direction() == Direction.DOWN){
            down_queue.offer(passenger);
        }
    }

    public synchronized Passenger remove_passenger(Direction direction, float max_weight){      //используем synchronized, чтоб два лифта не захватили себе одновременно одного и того же чела
        Queue<Passenger> target_queue = null;
        if(direction == Direction.UP){                                                          //смотря куда едет лифт (direction), ту очередь мы и выбираем
            target_queue = up_queue;
        }
        else if(direction == Direction.DOWN){
            target_queue = down_queue;
        }
        else if (direction == Direction.IDLE){
            return null;
        }
        Passenger next_passenger = target_queue.peek();                                         //смотрим параметры первого пассажира, не удаляя его из очереди
        if(next_passenger == null){                                                             //если пустая очередь. проверяем именно так, потому что, во-первых, это быстрее чем через размер очереди, а, во-вторых, это спасает от Race Conditions
            return null;
        }
        if(next_passenger.get_weight() <= max_weight){                                          //проверяем влезает ли по весу пассажир в лифт
            return target_queue.poll();                                                         //удаляем пассажира из очереди
        }
        return null;
    }

    public boolean wait_up(){                                                                   //возвращаем пустая очередь наверх или нет
        return !up_queue.isEmpty();
    }

    public boolean wait_down(){                                                                 //возвращаем пустая очередь наверх или нет
        return !down_queue.isEmpty();
    }

    public int get_number(){
        return number;
    }

    public void print_floor() {
        // Если на этаже никого нет, выводим одной короткой строкой
        if (!wait_up() && !wait_down()) {
            System.out.printf("  Этаж %2d: [пусто]%n", number);
            return;
        }

        System.out.printf("  Этаж %2d:%n", number);

        if (wait_up()) {
            System.out.println("    -> UP:");
            for (Passenger p : up_queue) {
                p.print_passenger();
            }
        }
        if (wait_down()) {
            System.out.println("    -> DOWN:");
            for (Passenger p : down_queue) {
                p.print_passenger();
            }
        }
    }
}
