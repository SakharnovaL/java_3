package lifts;

import buildings.Floor;
import buildings.House;
import models.Direction;
import passengers.Passenger;

import java.util.ArrayList;
import java.util.List;

public class Lift implements Runnable {
    private final int id;
    private final House house;
    private final float max_weight;

    //кто сейчас внутри
    private final List<Passenger> passengers = new ArrayList<>();

    //volatile, потому что читаются/пишутся из разных потоков (лифт + main при остановке)
    private volatile int current_floor;
    private volatile Direction direction = Direction.IDLE;
    private volatile boolean is_run = true;

    //тайминги (мс)
    private static final int MOVE_TIME_MS   = 800;  //проезд одного этажа
    private static final int DOOR_TIME_MS   = 400;  //открытие/закрытие дверей
    private static final int IDLE_SLEEP_MS  = 200;  //пауза, когда нечего делать

    //назначенные диспетчером вызовы: этаж -> направление
    private final java.util.Map<Integer, Direction> assigned = new java.util.concurrent.ConcurrentHashMap<>();

    public Lift(int id, House house, float max_weight, int start_floor) {
        this.id = id;
        this.house = house;
        this.max_weight = max_weight;
        this.current_floor = start_floor;
    }

    @Override
    public void run() {
        System.out.println("[Lift " + id + "] стартовал на этаже " + current_floor);
        try {
            while (is_run && !Thread.currentThread().isInterrupted()) {
                step();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("[Lift " + id + "] остановлен на этаже " + current_floor);
    }

    private void step() throws InterruptedException {
        //если есть пассажиры - едем по их направлению
        if (!passengers.isEmpty()) {
            //высадка на текущем этаже
            drop_off();

            //если после высадки пусто - надо решить, куда ехать дальше
            if (passengers.isEmpty()) {
                direction = Direction.IDLE;
                return;
            }

            //едем на один этаж в текущем направлении
            move_one_floor();

            //на новом этаже пробуем подобрать попутных
            pick_up();
            return;
        }

        //пассажиров нема - проверяем назначения от диспетчера
        Integer target = nearest_assigned_floor();
        if (target != null) {
            Direction dir = assigned.get(target);
            //на текущем этаже - сразу подбираем бедолагу
            if (target == current_floor) {
                direction = dir;
                pick_up_here();
                clear_assignment(target);
                return;
            }
            //едем в сторону target
            direction = (target > current_floor) ? Direction.UP : Direction.DOWN;
            move_one_floor();
            //на новом этаже, если он назначен - подбираем
            if (target == current_floor) {
                direction = dir;
                pick_up_here();
                clear_assignment(target);
            }
            return;
        }

        //пассажиров нет - ищем вызов
        //на текущем этаже
        if (try_pick_up_here()) {
            return;
        }

        //есть ли вызовы вообще?
        Direction call_dir = find_nearest_call_direction();
        if (call_dir == Direction.IDLE) {
            //вызовов нет, значит стоим
            direction = Direction.IDLE;
            Thread.sleep(IDLE_SLEEP_MS);
            return;
        }

        //едем в сторону ближайшего вызова
        direction = call_dir;
        move_one_floor();
        pick_up();
    }

    //ближайший назначенный этаж
    private Integer nearest_assigned_floor() {
        Integer best = null;
        int best_dist = Integer.MAX_VALUE;
        for (Integer f : assigned.keySet()) {
            int dist = Math.abs(f - current_floor);
            if (dist < best_dist) {
                best_dist = dist;
                best = f;
            }
        }
        return best;
    }

    //высадка
    private void drop_off() {
        boolean dropped = false;
        for (int i = passengers.size() - 1; i >= 0; i--) {
            Passenger p = passengers.get(i);
            if (p.get_final_floor() == current_floor) {
                p.set_arrive_time();
                passengers.remove(i);
                dropped = true;
                System.out.println("[Lift " + id + "] этаж " + current_floor
                        + ": вышел пассажир " + p.get_id()
                        + " (ждал " + p.get_wait_time_mils() + " мс, ехал "
                        + p.get_travel_time_mils() + " мс)");
            }
        }
        if (dropped) {
            //небольшая пауза на двери
            sleep_quiet(DOOR_TIME_MS);
        }
    }

    //посадка
    private void pick_up() {
        //сначала на текущем этаже
        pick_up_here();
    }

    private boolean try_pick_up_here() {
        //если на текущем этаже кто-то ждёт - подбираем и задаём направление
        for (Direction d : new Direction[]{Direction.UP, Direction.DOWN}) {
            Floor floor = house.get_floor(current_floor);
            boolean has = (d == Direction.UP) ? floor.wait_up() : floor.wait_down();
            if (has) {
                direction = d;
                pick_up_here();
                return true;
            }
        }
        return false;
    }

    private void pick_up_here() {
        Floor floor = house.get_floor(current_floor);
        boolean boarded = false;

        //пробуем подобрать в текущем направлении, если лифт не IDLE
        if (direction != Direction.IDLE) {
            boarded |= try_board_one(floor, direction);
        } else {
            //лифт пустой и IDLE - подбираем в любом направлении, какое есть
            if (floor.wait_up()) {
                direction = Direction.UP;
                boarded |= try_board_one(floor, Direction.UP);
            } else if (floor.wait_down()) {
                direction = Direction.DOWN;
                boarded |= try_board_one(floor, Direction.DOWN);
            }
        }

        if (boarded) {
            sleep_quiet(DOOR_TIME_MS);
        }
    }

    /**
     * Пытается посадить одного пассажира с этажа в заданном направлении,
     * если он влезает по суммарному весу.
     * @return true, если кто-то сел
     */
    private boolean try_board_one(Floor floor, Direction dir) {
        float free = max_weight - current_weight();
        if (free <= 0) {
            return false;
        }
        Passenger p = floor.remove_passenger(dir, free);
        if (p == null) {
            return false;
        }
        p.set_board_time();
        passengers.add(p);
        direction = dir;

        //снимаем назначение, если оно было на этот этаж/направление
        if (is_assigned(current_floor, dir)) {
            clear_assignment(current_floor);
        }
        System.out.println("[Lift " + id + "] этаж " + current_floor
                + ": сел пассажир " + p.get_id()
                + " (вес " + p.get_weight() + ", свободно было " + free + ")");
        return true;
    }

    //движение
    private void move_one_floor() throws InterruptedException {
        if (direction == Direction.UP) {
            if (current_floor < house.get_total_floors()) {
                current_floor++;
                System.out.println("[Lift " + id + "] -> этаж " + current_floor);
                Thread.sleep(MOVE_TIME_MS);
            } else {
                // упёрлись в верх -дальше некуда
                direction = Direction.DOWN;
            }
        } else if (direction == Direction.DOWN) {
            if (current_floor > 1) {
                current_floor--;
                System.out.println("[Lift " + id + "] -> этаж " + current_floor);
                Thread.sleep(MOVE_TIME_MS);
            } else {
                direction = Direction.UP;
            }
        } else {
            //IDLE просто стоим
            Thread.sleep(IDLE_SLEEP_MS);
        }
    }

    //поиск вызова
    /**
     * Ищет ближайший этаж, где есть ожидающие, и возвращает направление,
     * в котором лифту выгоднее ехать (UP/DOWN/IDLE).
     */
    private Direction find_nearest_call_direction() {
        int best_floor = -1;
        int best_dist = Integer.MAX_VALUE;
        Direction best_dir = Direction.IDLE;

        for (int f = 1; f <= house.get_total_floors(); f++) {
            if (f == current_floor) continue; //текущий уже проверили
            Floor floor = house.get_floor(f);
            boolean up = floor.wait_up();
            boolean down = floor.wait_down();
            if (!up && !down) continue;

            int dist = Math.abs(f - current_floor);
            if (dist < best_dist) {
                best_dist = dist;
                best_floor = f;
                best_dir = up ? Direction.UP : Direction.DOWN;
            }
        }
        return best_dir;
    }

    private float current_weight() {
        float sum = 0f;
        for (Passenger p : passengers) sum += p.get_weight();
        return sum;
    }

    private void sleep_quiet(int ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public void stop() {
        is_run = false;
    }

    //диспетчер назначает вызов этому лифту
    public void assign(int floor, Direction dir) {
        if (assigned.putIfAbsent(floor, dir) == null) {
            System.out.println("[Lift " + id + "] получил вызов: этаж " + floor + " " + dir);
        }
    }

    //проверка, назначен ли этот вызов на лифт
    public boolean is_assigned(int floor, Direction dir) {
        return assigned.get(floor) == dir;
    }

    //снимает назначение когда вызов отработан или отменен
    private void clear_assignment(int floor) {
        assigned.remove(floor);
    }

    //геттеры (для отчёта и диспетчера)
    public int get_id() { return id; }
    public int get_current_floor() { return current_floor; }
    public Direction get_direction() { return direction; }
    public int get_passenger_count() { return passengers.size(); }
    public float get_current_weight() { return current_weight(); }
}