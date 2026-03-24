public class Order {

    long orderId;
    Side side;
    double price;
    int qty;

    Order next;
    Order prev;

    PriceLevel level;

    public Order(long orderId, Side side, double price, int qty){

        this.orderId = orderId;
        this.side = side;
        this.price = price;
        this.qty = qty;
    }
}
