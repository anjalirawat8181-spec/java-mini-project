// File: src/Sale.java
import java.sql.Date;

public class Sale {
    private int id;
    private Date saleDate;
    private double totalAmount;

    public Sale(int id, Date saleDate, double totalAmount) {
        this.id = id;
        this.saleDate = saleDate;
        this.totalAmount = totalAmount;
    }

    public int getId() { return id; }
    public Date getSaleDate() { return saleDate; }
    public double getTotalAmount() { return totalAmount; }
}