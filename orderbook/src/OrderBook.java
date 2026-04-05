import java.util.*;

public class OrderBook {

    TreeMap<Double, PriceLevel> bids = new TreeMap<>(Collections.reverseOrder());
    TreeMap<Double, PriceLevel> asks = new TreeMap<>();

    HashMap<Long, Order> orderBook = new HashMap<>();

    ArrayList<Trade> trades = new ArrayList<>();


    PriceLevel bestBid(){
        if(bids.isEmpty()) return null;
        return bids.firstEntry().getValue();
    }

    PriceLevel bestAsk(){
        if(asks.isEmpty()) return null;
        return asks.firstEntry().getValue();
    }


    void addToBook(Order o){

        TreeMap<Double, PriceLevel> book =
                o.side == Side.BUY ? bids : asks;

        PriceLevel level = book.get(o.price);

        if(level == null){
            level = new PriceLevel(o.price);
            book.put(o.price, level);
        }

        level.addOrder(o);
        orderBook.put(o.orderId, o);
    }


    void removeOrder(Order o){

        PriceLevel level = o.level;
        if(level == null) return;

        if(o.prev != null)
            o.prev.next = o.next;
        else
            level.head = o.next;

        if(o.next != null)
            o.next.prev = o.prev;
        else
            level.tail = o.prev;

        level.totalQty -= o.qty;

        orderBook.remove(o.orderId);
    }

    List<Trade> getTrades(){
        return trades;
    }
}