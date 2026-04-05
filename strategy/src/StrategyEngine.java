import java.util.Collection;

public class StrategyEngine {

    OrderBook localBook = new OrderBook();
    MockOrderGenerator generator = new MockOrderGenerator();

    public void onUpdate(Order order){
        localBook.addToBook(order);
    }


    public double featureEngine(){

        double bidDepth = 0;
        double askDepth = 0;

        Collection<PriceLevel> bids =
                localBook.bids.values();

        for(PriceLevel bid : bids)
            bidDepth += bid.totalQty;

        Collection<PriceLevel> asks =
                localBook.asks.values();

        for(PriceLevel ask : asks)
            askDepth += ask.totalQty;

        if(bidDepth + askDepth == 0)
            return 0.5;

        return bidDepth / (bidDepth + askDepth);
    }


    public Order decide(){

        double imbalance = featureEngine();

        if(imbalance > 0.6)
            return generator.generate(0);

        if(imbalance < 0.4)
            return generator.generate(1);

        return null;
    }
}