// Класс, для создания запросов на вызов лифта
public class Request {
    final int floor;
    final Direction direction;

    public Request(int floor, Direction direction) {
        this.floor = floor;
        this.direction = direction;
    }
}
