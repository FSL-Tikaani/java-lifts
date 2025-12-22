import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

// Класс Диспетчер - система, которая управляет несколькими лифтами

class Dispatcher implements Runnable {
    final List<Elevator> elevators = new ArrayList<>();
    private final BlockingQueue<Request> requestQueue = new LinkedBlockingQueue<>();
    private final int maxFloor;

    public Dispatcher(int maxFloor) {
        this.maxFloor = maxFloor;
    }

    public void addElevator(Elevator elevator) {
        elevators.add(elevator);
    }

    // Функция для добавления нового запроса

    public void addRequest(Request request) {
        if (request.floor < 1 || request.floor > maxFloor) {
            System.err.println("Ошибка: недопустимый этаж " + request.floor);
            return;
        }

        try {
            requestQueue.put(request);
            log("Новый запрос: этаж " + request.floor + ", направление " + request.direction);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }


    // Основной цикл диспетчера

    @Override
    public void run() {
        try {
            while (!Thread.currentThread().isInterrupted()) {
                Request request = requestQueue.take();
                assignRequestToElevator(request);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log("Поток диспетчера прерван");
        }
    }


    // Алгоритм назначения запроса оптимальному лифту

    private void assignRequestToElevator(Request request) {
        Elevator bestElevator = null;
        double bestPriority = Double.MAX_VALUE;

        // Поиск лифта, который может принять запрос
        for (Elevator elevator : elevators) {
            if (elevator.canAcceptRequest(request)) {
                double priority = elevator.calculatePriority(request);
                if (priority < bestPriority) {
                    bestPriority = priority;
                    bestElevator = elevator;
                }
            }
        }

        // Если нашли подходящий лифт - назначаем запрос
        if (bestElevator != null) {
            bestElevator.addTarget(request.floor, request.direction);
            log("Запрос с этажа " + request.floor + " назначен лифту " + bestElevator.id);
        } else {
            // Если нет подходящих лифтов, назначаем ближайшему
            assignToNearestElevator(request);
        }
    }

    // Функция назначения ближайшего лифта

    private void assignToNearestElevator(Request request) {
        Elevator nearest = null;
        int minDistance = Integer.MAX_VALUE;

        for (Elevator elevator : elevators) {
            int distance = Math.abs(elevator.getCurrentFloor() - request.floor);
            if (distance < minDistance) {
                minDistance = distance;
                nearest = elevator;
            }
        }

        if (nearest != null) {
            nearest.addTarget(request.floor, request.direction);
            log("Запрос с этажа " + request.floor + " назначен ближайшему лифту " + nearest.id);
        }
    }

    private void log(String message) {
        System.out.println("Диспетчер: " + message);
    }
}