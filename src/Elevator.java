import java.util.Collections;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.concurrent.locks.ReentrantLock;

// Класс Лифт - отдельный поток со своей логикой движения

class Elevator implements Runnable {
    final int id;
    private int currentFloor = 1;
    private Direction direction = Direction.IDLE;
    private State state = State.STOPPED;

    // Очереди целей для движения вверх и вниз
    private final SortedSet<Integer> upTargets = new TreeSet<>();
    private final SortedSet<Integer> downTargets = new TreeSet<>(Collections.reverseOrder());

    // Lock для синхронизации доступа к состоянию лифта
    private final ReentrantLock lock = new ReentrantLock();
    private final Dispatcher dispatcher;

    // Константы для симуляции времени
    private static final int MOVING_TIME_MS = 1000;
    private static final int DOOR_OPEN_TIME_MS = 2000;
    private static final int UPDATE_TIME_MS = 500;

    public Elevator(int id, Dispatcher dispatcher) {
        this.id = id;
        this.dispatcher = dispatcher;
    }

    public int getCurrentFloor() {
        lock.lock();
        try {
            return currentFloor;
        } finally {
            lock.unlock();
        }
    }
    // Функция для добавления задания лифту

    public void addTarget(int floor, Direction direction) {
        lock.lock();
        try {
            if (floor == currentFloor) {
                // Если уже на целевом этаже, открываем двери
                state = State.DOORS_OPEN;
                log("Уже на целевом этаже " + floor + ", открываю двери");
                return;
            }

            if (direction == null) {
                // Внутренний вызов, определяем направление
                if (floor > currentFloor){
                    direction = Direction.UP;
                }else {
                    direction = Direction.DOWN;
                }
            }

            // Добавляем в очередь
            if (direction == Direction.UP) {
                upTargets.add(floor);
                log("Добавлена цель, направление: ВВЕРХ, этаж " + floor);
            } else {
                downTargets.add(floor);
                log("Добавлена цель, направление: вниз, этаж " + floor);
            }
        } finally {
            lock.unlock();
        }
    }

    //  Функция для запуска основного цикла диспетчера

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                processCycle();
                Thread.sleep(UPDATE_TIME_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("Поток прерван");
        }
    }


     // Фукнция для поверки состояния, движение, обработки остановок

    private void processCycle() throws InterruptedException {
        lock.lock();
        try {
            // Обработка состояния с открытыми дверями
            if (state == State.DOORS_OPEN) {
                // Закрываем двери после задержки
                lock.unlock();
                Thread.sleep(DOOR_OPEN_TIME_MS);
                lock.lock();
                state = State.STOPPED;
                log("Двери закрыты");
            }

            // Определение направления, если лифт простаивает
            if (direction == Direction.IDLE) {
                determineDirection();
            }

            // Движение в выбранном направлении
            if (direction == Direction.UP && !upTargets.isEmpty()) {
                moveOneFloor(Direction.UP);
            } else if (direction == Direction.DOWN && !downTargets.isEmpty()) {
                moveOneFloor(Direction.DOWN);
            } else {
                // Нет целей в текущем направлении - проверяем противоположное
                if (!upTargets.isEmpty() && upTargets.first() > currentFloor) {
                    direction = Direction.UP;
                    moveOneFloor(Direction.UP);
                } else if (!downTargets.isEmpty() && downTargets.first() < currentFloor) {
                    direction = Direction.DOWN;
                    moveOneFloor(Direction.DOWN);
                } else {
                    // Меняем направление если есть цели в другом направлении
                    changeDirectionIfNeeded();
                }
            }

            // Проверка, нужно ли остановиться на текущем этаже
            checkAndHandleStop();

        } finally {
            lock.unlock();
        }
    }

    // Функция определения направления движения при простое

    private void determineDirection() {
        if (!upTargets.isEmpty() && upTargets.first() > currentFloor) {
            direction = Direction.UP;
        } else if (!downTargets.isEmpty() && downTargets.first() < currentFloor) {
            direction = Direction.DOWN;
        } else if (!upTargets.isEmpty()) {
            direction = Direction.UP;
        } else if (!downTargets.isEmpty()) {
            direction = Direction.DOWN;
        }
    }

    // Функция перемещения на один этаж в указанном направлении

    private void moveOneFloor(Direction dir) throws InterruptedException {
        state = State.MOVING;
        if (dir == Direction.UP) {
            currentFloor++;
            log("Еду вверх на этаж " + currentFloor);
        } else {
            currentFloor--;
            log("Еду вниз на этаж " + currentFloor);
        }

        // Освобождаем lock перед sleep для избежания блокировок
        lock.unlock();
        try {
            Thread.sleep(MOVING_TIME_MS);
        } finally {
            lock.lock();
        }
    }

    // Функция смены направления

    private void changeDirectionIfNeeded() {
        if (direction == Direction.UP && !downTargets.isEmpty()) {
            direction = Direction.DOWN;
        } else if (direction == Direction.DOWN && !upTargets.isEmpty()) {
            direction = Direction.UP;
        } else if (upTargets.isEmpty() && downTargets.isEmpty()) {
            direction = Direction.IDLE;
            state = State.STOPPED;
        }
    }


    // Функция проверки остановки на текущем этаже и обработки прибытия
    private void checkAndHandleStop() throws InterruptedException {
        boolean shouldStop = false;

        // Проверка целей в текущем направлении
        if (direction == Direction.UP && upTargets.contains(currentFloor)) {
            upTargets.remove(currentFloor);
            shouldStop = true;
        } else if (direction == Direction.DOWN && downTargets.contains(currentFloor)) {
            downTargets.remove(currentFloor);
            shouldStop = true;
        }

        // Если лифт стоит и на этаже есть цель
        if (direction == Direction.IDLE &&
                (upTargets.contains(currentFloor) || downTargets.contains(currentFloor))) {
            upTargets.remove(currentFloor);
            downTargets.remove(currentFloor);
            shouldStop = true;
        }

        if (shouldStop) {
            state = State.DOORS_OPEN;
            log("Прибыл на этаж " + currentFloor + ", открываю двери");

            // Освобождаем lock перед sleep
            lock.unlock();
            Thread.sleep(DOOR_OPEN_TIME_MS);
            lock.lock();
        }
    }

    // Функция выбора лифта
    public double calculatePriority(Request request) {
        lock.lock();
        try {
            int distance = Math.abs(currentFloor - request.floor);

            // Лифт простаивает - хороший кандидат
            if (direction == Direction.IDLE) {
                // Небольшой штраф за простой
                return distance + 0.5;
            }

            // Лифт движется в том же направлении, что и запрос
            if (direction == request.direction) {
                if (direction == Direction.UP && request.floor >= currentFloor) {
                    // Отличный кандидат
                    return distance;
                }
                if (direction == Direction.DOWN && request.floor <= currentFloor) {
                    // Отличный кандидат
                    return distance;
                }
            }
            // Лифт движется в другом направлении - большой штраф
            return distance + 10.0;
        } finally {
            lock.unlock();
        }
    }


    // Функция для проверки возможности принять запрос

    public boolean canAcceptRequest(Request request) {
        lock.lock();
        try {
            // Лифт с открытыми дверями не может принять запрос
            if (state == State.DOORS_OPEN) return false;

            // Простаивающий лифт может принять любой запрос
            if (direction == Direction.IDLE) return true;

            // Лифт движется в том же направлении
            if (direction == request.direction) {
                if (direction == Direction.UP && request.floor >= currentFloor) {
                    return true;
                }
                if (direction == Direction.DOWN && request.floor <= currentFloor) {
                    return true;
                }
            }

            return false;
        } finally {
            lock.unlock();
        }
    }

    // Функция логирования

    private void log(String message) {
        System.out.printf("Лифт %d: %s [этаж: %d, направление: %s, состояние: %s]%n",
                id, message, currentFloor, direction, state);
    }
}