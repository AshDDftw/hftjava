import java.sql.Timestamp;

public class messageSchema {

    private long timestamp;
    private String symbolId;
    private double price;
    private int quantity;
    private byte side;
    private byte type;


    public messageSchema(long timestamp, String symbolId, double price, int quantity, byte side, byte type) {

        this.timestamp = timestamp;
        this.symbolId = symbolId;
        this.price = price;
        this.quantity = quantity;
        this.side = side;
        this.type = type;

    }

}
