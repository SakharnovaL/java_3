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

## Список литературы
* многопоточность в Java - https://javarush.com/groups/posts/6462-kofe-breyk-254-demistifikacija-mnogopotochnosti-v-java-prakticheskoe-rukovodstvo-s-primerami
* https://javarush.com/groups/posts/1993-mnogopotochnostjh-chto-delajut-metodih-klassa-thread
* nanoTime - https://stackoverflow.com/questions/510462/is-system-nanotime-completely-useless/54566928#54566928
* ключевое слово volatile (кратко) - https://javarush.com/groups/posts/1998-upravlenie-potokami-metodih-volatile-i-yield
* ключевое слово volatile (подробно) - https://javarush.com/quests/lectures/questmultithreading.level06.lecture04
* ConcurrentLinkedQueue - https://javarush.com/quests/lectures/questservlets.level19.lecture03
* Enum - https://javarush.com/groups/posts/1963-kak-ispoljhzovatjh-klass-enum
* ConcurrentHashMap - https://javarush.com/quests/lectures/questservlets.level19.lecture02
* ArrayList - https://javarush.com/groups/posts/1935-udalenie-ehlementa-iz-spiska-arraylist
* putIfAbsent - https://javarush.com/groups/posts/524-khvatit-pisatjh-ciklih-top-10-luchshikh-metodov-dlja-rabotih-s-kollekcijami-iz-java8
* peek(), poll(), offer() - https://www.examclouds.com/ru/java/java-core-russian/interface-queue?ysclid=mxnastjv8z602987481
* ThreadLocalRandom (потокобезопасный рандом в генераторе) - https://javarush.com/quests/lectures/jru.module2.lecture26
* InterruptedException (обработка прерывания сна) - https://javarush.com/quests/lectures/questcore.level06.lecture09
