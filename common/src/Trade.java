public class Trade {
//    public long tradeid;
    public long buyid;
    public long sellid;
    public double price;
    public int qty;


    Trade(long buyid, long sellid, double price, int qty){

//        this.tradeid = tradeid;
        this.buyid = buyid;
        this.sellid = sellid;
        this.price = price;
        this.qty = qty;
    }
}
