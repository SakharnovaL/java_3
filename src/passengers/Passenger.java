package passengers;
import models.Direction;                                                            //чтоб можно было использовать константы
//надо добавить распознавание на какой этаж едет пассажир
public class Passenger{
    //неизменяемые поля, которые заполняются при создании пассажира
    private final int id;                                                           //номер пассажира
    private final float weight;                                                     //его вес
    private final int start_floor;                                                  //этаж, с которого едет пассажир
    private final int final_floor;                                                  //этаж, на который пассажир должен приехать
    private final long call_time;                                                   //время, когда пассажир нажал на кнопку. long потому что System.nanoTime() возвращает тип long
    //изменяемые поля, которые мы получаем во время выполнения основной программы
    private volatile long board_time;                                               //время, когда пассажир зашел в лифт. long по той же причине, что и call_time. volatile надо, чтоб потоки не работали со своими локальными копиями, что привелобы в вакханалии, и плюсом, чтоб на ОС, где не предусмотрены 64 битные переменные, long и double вели себя точно так же как и на ОС, где 64 битные переменные поддерживаются
    private volatile long arrive_time;                                              //время прибытия

    public Passenger(int id, float weight, int start_floor, int final_floor){       //конструктор
        this.id = id;
        this.weight = weight;
        this.start_floor = start_floor;
        this.final_floor = final_floor;
        this.call_time = System.nanoTime();                                         //фиксируем точное время создание задачи. nanoTime удобнее всего использовать для рассчета разницы времени, потому что тот же Instant.now зависит от часового пояса. наш же метод измеряет наносекунды, не зависимо от часового пояса
    }

    public void set_board_time(){                                                   //сеттер время захода в лифт
        this.board_time = System.nanoTime();
    }

    public void set_arrive_time(){                                                  //сеттер время прибытия на нужный этаж
        this.arrive_time = System.nanoTime();
    }

    public long get_wait_time_mils(){                                               //функция, которая рассчитывает сколько в милисекундах чел прождал лифт
        if (board_time == 0){                                                       //если лифт еще не приехал
            return 0;
        }
        return (board_time - call_time) / 1000000;
    }

    public long get_travel_time_mils(){                                             //функция, которая рассчитвает сколько в милисекундах чел ехал до нужного этажа
        if (board_time == 0 || arrive_time == 0){                                   //если лифт еще не приехал или еще не доехал до нужного этажа
            return 0;
        }
        return (arrive_time - board_time) / 1000000;
    }

    public Direction get_direction(){
        if (start_floor > final_floor){
            return Direction.DOWN;
        }
        else if (start_floor < final_floor){
            return Direction.UP;
        }
        return Direction.IDLE;
    }
    //геттеры для всех атрибутов класса
    public int get_id(){
        return id;
    }

    public float get_weight(){
        return weight;
    }

    public int get_start_floor(){
        return start_floor;
    }

    public int get_final_floor(){
        return final_floor;
    }

    public long get_call_time(){
        return call_time;
    }

    public long get_board_time(){
        return board_time;
    }

    public long get_arrive_time(){
        return arrive_time;
    }

    public void print_passenger(){                                                  //вывод информации о пассажире
        System.out.println("вошел пассажир " + id + ". он стоит на " + start_floor + " этаже, а ему нужно на " + final_floor);
        System.out.println("время нажатия на кнопку: " + call_time + ". время приезда лифта: " + board_time + ". время прибытия на нужный этаж: " + arrive_time);
    }
}