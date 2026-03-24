import java.util.Map;

import static java.lang.Integer.min;

public class MatchingEngine {

    OrderBook book = new OrderBook();


    public void process(Order incoming){

        if(incoming.side == Side.BUY){
            matchBuy(incoming);
        }
        else{
            matchSell(incoming);
        }

        if(incoming.qty > 0){
            book.addToBook(incoming);
        }

    }


    void matchBuy(Order o) {

        while (o.qty > 0 && !book.asks.isEmpty()) {

            Map.Entry<Double, PriceLevel> best = book.asks.firstEntry();

            if (o.price < best.getKey())
                break;

            PriceLevel level = best.getValue();
            Order sell = level.head;

            int traded = min(o.qty, sell.qty);

            o.qty -= traded;
            sell.qty -= traded;


            book.trades.add(new Trade(
                            o.orderId,
                            sell.orderId,
                            best.getKey(),
                            traded
                    )
            );

            level.totalQty -= traded;

            if (sell.qty == 0)
                book.removeOrder(sell);

            if (level.head == null) {
                book.asks.remove(best.getKey());
            }
        }
    }

    void matchSell(Order o){

        while(o.qty > 0 && !book.bids.isEmpty()){

            Map.Entry<Double, PriceLevel> best = book.bids.firstEntry();

            if(o.price > best.getKey())
                break;

            PriceLevel level = best.getValue();
            Order buy = level.head;

            int traded = min(o.qty, buy.qty);

            o.qty -= traded;
            buy.qty -= traded;


            book.trades.add( new Trade(
                            o.orderId,
                            buy.orderId,
                            best.getKey(),
                            traded
                    )
            );

            level.totalQty -= traded;

            if(buy.qty == 0)
                book.removeOrder(buy);

            if(level.head == null){
                book.bids.remove(best.getKey());
            }
        }
    }



}
