import com.sun.source.tree.Tree;

import java.util.*;

public class OrderBook {

    TreeMap<Double, PriceLevel> bids = new TreeMap<>(Collections.reverseOrder());

    TreeMap<Double, PriceLevel> asks= new TreeMap<>();

    HashMap<Long, Order> orderBook = new HashMap<>();

    ArrayList<Trade> trades = new ArrayList<>();

    PriceLevel bestBid(){
        return bids.firstEntry().getValue();
    }

    PriceLevel bestAsk(){
        return asks.firstEntry().getValue();

//        PriceLevel level = asks.get(o.price);
//
//        if(level == null){
//            level = new PriceLevel();
//            asks.put(o.price, level);
//        }
//            level.addOrder(o);
//
//        return level;
    }

    boolean orderExists(Order o){

        PriceLevel level = asks.get(o.price);

        if(level == null){
            return false;
        }
        return true;
    }

     void addToBook(Order o){

        TreeMap<Double, PriceLevel> book = o.side == Side.BUY ? bids : asks;

        PriceLevel level  = book.get(o.price);


        if(level == null){

            level = new PriceLevel(o.price);
//            level.addOrder(o);
            book.put(o.price, level);
        }
//        asks.put(o.price, level);
        orderBook.put(o.orderId, o);
        level.addOrder(o);
    }

     void removeOrder(Order o){

        PriceLevel level = o.level;

        if(o.level == null) return;

        if(o.prev != null){
            o.prev.next = o.next;
        }
        else{
            level.head = o.next;
        }


        if(o.next != null){
            o.next.prev = o.prev;
        }
        else{
            level.tail = o.prev;
        }

        orderBook.remove(o.orderId);

    }


    List<Trade> getTrades(){
        return trades;
    }

}
