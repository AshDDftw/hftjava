import java.util.Random;

public class MockOrderGenerator {

    private final Random rand = new Random();
    private long nextId = 1;

    private final double basePrice = 100.50;
    private final double tick = 0.01;

    public Order generate() {

        Side side = rand.nextBoolean() ? Side.BUY : Side.SELL;

        double price = basePrice + (rand.nextInt(11) - 5) * tick;

        int qty = rand.nextInt(200) + 10;

        return new Order(nextId++, side, price, qty);
    }
}