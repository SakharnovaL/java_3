package lifts;

import buildings.Floor;
import buildings.House;
import models.Direction;

import java.util.List;

/**
 * Центральный диспетчер: раз в TICK_MS сканирует этажи с ожидающими
 * и назначает каждый вызов наиболее подходящему лифту
 * Вызов = (этаж, направление)
 * Один вызов назначается только одному лифту
 */
public class Dispatcher implements Runnable {
    private final House house;
    private volatile boolean is_run = true;
    private static final int TICK_MS = 300;

    public Dispatcher(House house) {
        this.house = house;
    }

    @Override
    public void run() {
        System.out.println("[Dispatcher] стартовал");
        try {
            while (is_run && !Thread.currentThread().isInterrupted()) {
                dispatch_once();
                Thread.sleep(TICK_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("[Dispatcher] остановлен");
    }

    //один проход: для каждого вызова ищем лучший лифт
    private void dispatch_once() {
        List<Lift> lifts = house.get_lifts();
        int total_floors = house.get_total_floors();

        for (int f = 1; f <= total_floors; f++) {
            Floor floor = house.get_floor(f);

            //вызов вверх
            if (floor.wait_up()) {
                assign_if_better(f, Direction.UP, lifts);
            }
            //вызов вниз
            if (floor.wait_down()) {
                assign_if_better(f, Direction.DOWN, lifts);
            }
        }
    }

    /**
     * Назначает вызов (floor, dir) лучшему лифту, если у него ещё нет
     * назначения на этот этаж/направление
     */
    private void assign_if_better(int floor, Direction dir, List<Lift> lifts) {
        //проверяем назначен ли вызов уже комуто
        for (Lift lift : lifts) {
            if (lift.is_assigned(floor, dir)) {
                return; //вызов уже обрабатывается, второй раз не назначаем
            }
        }

        //ищем лучший своьодный лифт
        Lift best = null;
        int best_priority = Integer.MAX_VALUE;
        int best_dist = Integer.MAX_VALUE;

        for (Lift lift : lifts) {
            //уже назначен на этот вызов - скип
            if (lift.is_assigned(floor, dir)) {
                return;
            }
            int pr = priority(lift, floor, dir);
            if (pr < 0) continue; //лифт не подходит (full)
            int dist = Math.abs(lift.get_current_floor() - floor);

            if (pr < best_priority || (pr == best_priority && dist < best_dist)) {
                best_priority = pr;
                best_dist = dist;
                best = lift;
            }
        }

        if (best != null) {
            best.assign(floor, dir);
        }
    }

    /**
     * Приоритет лифтов:
     *  0 — лифт IDLE и пуст (идеально)
     *  1 — едет в ту же сторону и ещё не проехал этаж
     *  2 — едет в ту же сторону, но этаж уже позади
     *  3 — едет в противоположную сторону
     * -1 — лифт полон (не берём)
     */
    private int priority(Lift lift, int floor, Direction call_dir) {
        if (lift.get_current_weight() >= house.get_lift_capacity()) {
            return -1;
        }
        Direction lift_dir = lift.get_direction();
        int lift_floor = lift.get_current_floor();

        if (lift_dir == Direction.IDLE) {
            return 0;
        }
        if (lift_dir == call_dir) {
            //едет в ту же сторону
            if (call_dir == Direction.UP && lift_floor <= floor) return 1;
            if (call_dir == Direction.DOWN && lift_floor >= floor) return 1;
            return 2; //уже проехал
        }
        return 3; //противоположная сторона
    }

    public void stop() {
        is_run = false;
    }
}