public class PriceLevel {

    double price;

    int totalQty;

    Order head;
    Order tail;


    PriceLevel(double price){
        this.price = price;
    }

    void addOrder(Order o){

        if(head == null){
            head = tail = o;
        }
        else{
            tail.next = o;
            o.prev = tail;
            tail = o;
        }

        totalQty = o.qty;
        o.level = this;
    }
}
