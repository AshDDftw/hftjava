public class OrderBookSimulation {

    public static void main(String[] args) {

        MatchingEngine engine = new MatchingEngine();
        MockOrderGenerator generator = new MockOrderGenerator();

        while (true) {

            Order o = generator.generate(0);

            engine.process(o);

            for (Trade t : engine.book.getTrades()) {

                System.out.println(
                        "TRADE " +
                                t.qty + " @ " +
                                t.price +
                                " | BUY " + t.buyid +
                                " SELL " + t.sellid
                );
            }

            engine.book.getTrades().clear();
        }
    }
}