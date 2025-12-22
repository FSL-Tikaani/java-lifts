import java.util.ArrayList;
import java.util.List;

public class Main {

    private static final int FLOORS = 15;
    private static final int ELEVATORS = 3;

    public static void main(String[] args) {
        // Создание диспетчера
        Dispatcher dispatcher = new Dispatcher(FLOORS);

        // Создание лифтов и запуск их потоков
        List<Thread> elevatorThreads = new ArrayList<>();
        for (int i = 1; i <= ELEVATORS; i++) {
            Elevator elevator = new Elevator(i, dispatcher);
            dispatcher.addElevator(elevator);
            Thread elevatorThread = new Thread(elevator, "Lift" + i);
            elevatorThreads.add(elevatorThread);
            elevatorThread.start();
        }

        // Запуск диспетчера
        Thread dispatcherThread = new Thread(dispatcher, "Dispatcher");
        dispatcherThread.start();

        // Тестирование
        try {
            dispatcher.addRequest(new Request(3, Direction.UP));
            Thread.sleep(4000);

            dispatcher.elevators.getFirst().addTarget(7, null);
            Thread.sleep(5000);

            dispatcher.addRequest(new Request(5, Direction.DOWN));
            Thread.sleep(4000);

            dispatcher.elevators.get(1).addTarget(1, null);
            Thread.sleep(6000);

            dispatcher.addRequest(new Request(8, Direction.UP));
            dispatcher.addRequest(new Request(2, Direction.DOWN));
            dispatcher.addRequest(new Request(6, Direction.UP));

            Thread.sleep(15000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("Главный поток прерван");
        } finally {
            // Завершение всех потоков
            System.out.println("Остановка всех потоков...");
            elevatorThreads.forEach(Thread::interrupt);
            dispatcherThread.interrupt();

            // Ожидание завершения потоков
            elevatorThreads.forEach(thread -> {
                try {
                    thread.join(1000);
                }
                catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });

            try {
                dispatcherThread.join(1000);
            }
            catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }
}