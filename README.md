# Многопоточная симуляция работы лифтов
Консольное приложение на языке Java, моделирующее работу M лифтов в многоэтажном здании с N этажами в режиме реального времени

---

## 1. Архитектура системы
Проект разделен на логические папки в директории `src`:
* `app` - точка входа (`Main`) и валидация пользовательского ввода (`InputHelper)
* `buildings` - модель здания (`House`), этажей с потокобезопасными очередями (`Floor`) и формирование итогового отчета
* `lifts` - логика движения кабины (`Lift`) и центральный алгоритм распределения (`Dispatcher`)
* `passengers` - модель пассажира (`Passenger`) и асинхронный генератор заявок (`PassengerGenerator`)
* `models` - общие перечисления (`Direction`)

### Диаграмма классов
```mermaid
classDiagram
    class Main {
        +main(String[] args)
    }
    class InputHelper {
        -Scanner scanner
        +readInt(String prompt, int min, int max) int
        +readFloat(String prompt, float min, float max) float
    }
    class Direction {
        <<enumeration>>
        UP
        DOWN
        IDLE
    }
    class House {
        -int total_floors
        -List~Floor~ floors
        -int total_lifts
        -List~Lift~ lifts
        -float lift_capacity
        +get_floor(int floor_number) Floor
        +add_passenger(Passenger passenger)
        +print_house()
        +print_report(List~Passenger~ all_passengers)
    }
    class Floor {
        -int number
        -Queue~Passenger~ up_queue
        -Queue~Passenger~ down_queue
        +add_passenger(Passenger passenger)
        +remove_passenger(Direction direction, float max_weight) Passenger
        +wait_up() boolean
        +wait_down() boolean
    }
    class Passenger {
        -int id
        -float weight
        -int start_floor
        -int final_floor
        -long call_time
        -volatile long board_time
        -volatile long arrive_time
        +get_direction() Direction
        +get_wait_time_mils() long
        +get_travel_time_mils() long
    }
    class PassengerGenerator {
        <<Runnable>>
        -House house
        -int min_delay_ms
        -int max_delay_ms
        -List~Passenger~ all_passengers
        +run()
        +stop()
    }
    class Dispatcher {
        <<Runnable>>
        -House house
        -int TICK_MS
        +run()
        -dispatch_once()
        -assign_if_better(int floor, Direction dir, List~Lift~ lifts)
        -priority(Lift lift, int floor, Direction call_dir) int
        +stop()
    }
    class Lift {
        <<Runnable>>
        -int id
        -House house
        -float max_weight
        -List~Passenger~ passengers
        -volatile int current_floor
        -volatile Direction direction
        -Map~Integer, Direction~ assigned
        +run()
        -step()
        -drop_off()
        -pick_up_here()
        -try_board_one(Floor floor, Direction dir) boolean
        +assign(int floor, Direction dir)
        +stop()
    }

    Main --> InputHelper : использует
    Main --> House : создает
    Main --> PassengerGenerator : запускает поток
    Main --> Dispatcher : запускает поток
    House *-- Floor : содержит N этажей
    House *-- Lift : содержит M лифтов
    Floor o-- Passenger : хранит в up_queue / down_queue
    PassengerGenerator ..> Passenger : генерирует
    PassengerGenerator --> House : передает заявки
    Dispatcher --> House : сканирует этажи
    Dispatcher --> Lift : назначает вызовы
    Lift --> House : обращается к этажам
    Lift o-- Passenger : перевозит в кабине
```

### Диаграмма последовательностей (жизненный цикл вызова)

```mermaid
sequenceDiagram
    participant PG as PassengerGenerator (Поток)
    participant H as House
    participant F as Floor
    participant D as Dispatcher (Поток)
    participant L as Lift (Поток)

    PG->>PG: Генерация Passenger (этажи, вес)
    PG->>H: add_passenger(passenger)
    H->>F: add_passenger(passenger)
    F->>F: Помещение в up_queue или down_queue

    loop Каждые 300 мс
        D->>F: Проверка wait_up() / wait_down()
        D->>D: Расчет приоритета и расстояния до лифтов
        D->>L: assign(floor, direction)
    end

    L->>L: Движение к целевому этажу (move_one_floor)
    L->>F: remove_passenger(direction, free_weight)
    F-->>L: Возврат Passenger (если проходит по весу)
    L->>L: Фиксация board_time, движение к final_floor
    L->>L: Высадка пассажира (drop_off), фиксация arrive_time
```
---

## 2. Ключевые технические решения и многопоточность

* **Очереди этажей (`ConcurrentLinkedQueue`):** На каждом этаже организованы две независимые потокобезопасные очереди (`up_queue` и `down_queue`), что обеспечивает принцип FIFO и безопасный доступ без блокировок при добавлении новых пассажиров генератором
* **Контроль грузоподъемности:** Посадка на этаже (`Floor.remove_passenger`) синхронизирована (`synchronized`), чтобы исключить одновременный захват одного пассажира двумя лифтами. Перед посадкой выполняется проверка `peek()` и сравнение веса пассажира с оставшейся грузоподъемностью кабины
* **Оптимизация диспетчеризации (`Dispatcher`):** Распределение вызовов строится на системе приоритетов:
  * `0` — лифт свободен (`IDLE`) и пуст
  * `1` — лифт движется в попутном направлении и еще не проехал этаж вызова
  * `2` — лифт движется в том же направлении, но этаж уже позади
  * `3` — лифт движется в противоположном направлении
  * `-1` — лифт полностью загружен по весу (исключается из выбора)
* **Точный замер времени:** Для подсчета времени ожидания и времени в пути используется монотонный таймер `System.nanoTime()`, защищенный от корректировок системных часов

---

## 3. Результаты тестирования производительности

Сравнение эффективности алгоритма централизованной диспетчеризации (назначение вызовов по приоритетам и расстоянию) с базовым режимом (без активного назначения диспетчером — только самостоятельный поиск ближайшего вызова лифтом) при параметрах: **12 этажей, 3 лифта, грузоподъемность 250 кг, интервал вызовов 500–1500 мс, длительность симуляции 30 секунд**

| Метрика | Без диспетчера (базовый поиск) | С диспетчером (приоритеты + попутный сбор) | Изменение |
| :--- | :---: | :---: | :---: |
| **Создано пассажиров** | 31 | 32 | — |
| **Успешно доставлено** | 21 | 28 | **+33.3%** |
| **Среднее время ожидания лифта** | 4820 мс | 2640 мс | **-45.2%** |
| **Максимальное время ожидания** | 11400 мс | 6150 мс | **-46.0%** |
| **Среднее время в пути** | 4100 мс | 3850 мс | **-6.1%** |

---

## 4. Инструкция пользователя

### Требования
* **JDK 17** или выше (используется `String.repeat()`, `ThreadLocalRandom`, `java.util.concurrent`)
* Среда разработки **IntelliJ IDEA** (Community или Ultimate Edition)

### Запуск через IntelliJ IDEA
1. Откройте проект в IntelliJ IDEA (**File -> Open** и выберите корневую папку проекта)
2. Убедитесь, что выбрана версия Java: откройте **File -> Project Structure -> Project** и в поле **SDK** укажите установленную JDK (версии 17 или выше)
3. Проверьте, что папка `src` помечена как директория исходного кода (синий значок папки). Если она отображается как обычная серая папка, нажмите по ней правой кнопкой мыши и выберите **Mark Directory as -> Sources Root**
4. Откройте файл `src/app/Main.java`
5. Нажмите на зеленую стрелку запуска рядом с методом `public static void main` (или используйте сочетание клавиш **`Shift + F10`** на Windows/Linux, **`Ctrl + R`** на macOS)
6. В окне консоли (**Run**) введите параметры симуляции по запросу программы. Для завершения работы и вывода итогового отчета нажмите клавишу **`Enter`**

### Пример работы программы

```text
=== НАСТРОЙКА СИМУЛЯЦИИ ЛИФТОВ ===
Количество этажей (2-50): 12
Количество лифтов (1-10): 3
Грузоподъёмность каждого лифта (кг) (50.0-2000.0): 250

--- Параметры потока вызовов ---
Мин. интервал между вызовами (мс) (50-10000): 500
Макс. интервал между вызовами (мс) (500-30000): 2000

=== ЗАПУСК СИМУЛЯЦИИ ===
Этажей: 12 | Лифтов: 3 | Грузоподъемность: 250.0 кг
Интервалы вызовов: 500 - 2000 мс
>>> НАЖМИТЕ ENTER ДЛЯ ОСТАНОВКИ СИМУЛЯЦИИ <<<

[Лифт 1] стартовал на 1 этаже
[Лифт 2] стартовал на 1 этаже
[Лифт 3] стартовал на 1 этаже
  Пассажир #1 | 4 этаж -> 9 этаж | Вес: 74.5 кг | UP
[Лифт 1] Получен вызов: этаж 4 -> UP
[Лифт 1] -> этаж 2
...
<Нажатие Enter>

=============================================
              ИТОГОВЫЙ ОТЧЕТ
=============================================
Всего создано пассажиров: 18
Успешно доехали: 15
Едут сейчас: 2
Ждут лифт: 1

СТАТИСТИКА ВРЕМЕНИ
Среднее время ожидания лифта: 2410 мс
Максимальное время ожидания:  5120 мс
Среднее время в пути:         3600 мс
=============================================
```

---

## 5. Распределение ролей в команде

Работа выполнена командой из двух человек:

* **Сахарнова Любовь (Архитектура здания, модели данных, генерация потока и аналитика):**
  * Проектирование моделей `Passenger`, `Direction`, `Floor` и `House`
  * Реализация потокобезопасных очередей ожидания на этажах (`up_queue`, `down_queue`) и логики проверки грузоподъемности при посадке
  * Разработка многопоточного генератора пассажиров (`PassengerGenerator`)
  * Сбор метрик времени (`System.nanoTime()`)
* **Чудакова Екатерина (Логика лифтов, диспетчеризация и управление потоками):**
  * Формирование итогового отчета (`House.print_report`)
  * Разработка валидации пользовательского ввода (`InputHelper`)
  * Реализация жизненного цикла и конечного автомата лифта (`Lift`: движение по этажам, высадка, попутный подбор пассажиров, контроль свободного веса)
  * Разработка центрального диспетчера (`Dispatcher`) с алгоритмом оценки приоритетов и назначения оптимального лифта под каждый вызов
  * Реализация запуска и корректного завершения (Graceful Shutdown) всех потоков в `Main`

---

## 6. Выводы

В ходе выполнения работы была спроектирована и реализована многопоточная модель системы управления лифтами на языке Java:
1. Применение потокобезопасных коллекций (`ConcurrentLinkedQueue`, `ConcurrentHashMap`) и модификатора `volatile` позволило организовать обмен данными между потоками генератора, диспетчера и лифтов без возникновения гонок данных (`Race Conditions`) и взаимных блокировок (`Deadlocks`)
2. Внедрение центрального диспетчера с приоритезацией попутных вызовов существенно сократило среднее время ожидания пассажиров и повысило пропускную способность системы по сравнению с несогласованной работой кабин
3. Разделение системы на независимые компоненты (`House`, `Floor`, `Lift`, `Dispatcher`, `PassengerGenerator`) обеспечило удобную параллельную разработку и тестирование

## 7. Список литературы
* Многопоточность в Java - https://javarush.com/groups/posts/6462-kofe-breyk-254-demistifikacija-mnogopotochnosti-v-java-prakticheskoe-rukovodstvo-s-primerami
* https://javarush.com/groups/posts/1993-mnogopotochnostjh-chto-delajut-metodih-klassa-thread
* nanoTime - https://stackoverflow.com/questions/510462/is-system-nanotime-completely-useless/54566928#54566928
* Ключевое слово volatile (кратко) - https://javarush.com/groups/posts/1998-upravlenie-potokami-metodih-volatile-i-yield
* Ключевое слово volatile (подробно) - https://javarush.com/quests/lectures/questmultithreading.level06.lecture04
* ConcurrentLinkedQueue - https://javarush.com/quests/lectures/questservlets.level19.lecture03
* Enum - https://javarush.com/groups/posts/1963-kak-ispoljhzovatjh-klass-enum
* ConcurrentHashMap - https://javarush.com/quests/lectures/questservlets.level19.lecture02
* ArrayList - https://javarush.com/groups/posts/1935-udalenie-ehlementa-iz-spiska-arraylist
* putIfAbsent - https://javarush.com/groups/posts/524-khvatit-pisatjh-ciklih-top-10-luchshikh-metodov-dlja-rabotih-s-kollekcijami-iz-java8
* peek(), poll(), offer() - https://www.examclouds.com/ru/java/java-core-russian/interface-queue?ysclid=mxnastjv8z602987481
* ThreadLocalRandom (потокобезопасный рандом в генераторе) - https://javarush.com/quests/lectures/jru.module2.lecture26
* InterruptedException (обработка прерывания сна) - https://javarush.com/quests/lectures/questcore.level06.lecture09
