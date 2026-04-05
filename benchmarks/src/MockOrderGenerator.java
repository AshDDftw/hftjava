import java.util.Random;

public class MockOrderGenerator {

    private final Random rand = new Random();
    private long nextId = 1;

    private final double basePrice = 100.50;
    private final double tick = 0.01;
    Side side;

    public Order generate(int i) {

//        Side side = rand.nextBoolean() ? Side.BUY : Side.SELL;

        if(i == 0){
            side = Side.BUY;
        }
        else if(i == 1){
            side = Side.SELL;
        }
        else if(i == 2){
            side = rand.nextBoolean() ? Side.BUY : Side.SELL;
        }

        double price = basePrice + (rand.nextInt(11) - 5) * tick;

        int qty = rand.nextInt(200) + 10;

        return new Order(nextId++, side, price, qty);
    }
}