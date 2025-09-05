package org.example.model;
import java.math.BigDecimal;
import java.util.Objects;


public class Item {
    private final String barcode;
    private final String description;
    private final BigDecimal price;

    public Item(String barcode, String description, BigDecimal price) {
        this.barcode = barcode;
        this.description = description;
        this.price = price;
    }

    public String getBarcode() {
        return barcode;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    @Override
    public String toString() {
        return description + " (" + barcode + ") - $" + price;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Item)) return false;
        Item item = (Item) o;
        return Objects.equals(barcode, item.barcode);
    }

    @Override
    public int hashCode() {
        return Objects.hash(barcode);
    }

}
