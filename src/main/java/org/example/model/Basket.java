package org.example.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;


public class Basket {
    private final Map<String, Integer> quantities = new HashMap<>();

    public void add(String barcode) {
        quantities.merge(barcode, 1, Integer::sum);
    }

    public void removeOne(String barcode) {
        quantities.computeIfPresent(barcode, (b, q) -> q > 1 ? q - 1 : null);
    }

    public Map<String, Integer> getQuantitiesView() {
        return Collections.unmodifiableMap(quantities);
    }

    public boolean isEmpty() {
        return quantities.isEmpty();
    }

    public BigDecimal total(PriceBook priceBook) {
        BigDecimal sum = BigDecimal.ZERO;
        for (Map.Entry<String, Integer> e : quantities.entrySet()) {
            Item item = priceBook.findByBarcode(e.getKey());
            if (item != null) {
                sum = sum.add(item.getPrice().multiply(BigDecimal.valueOf(e.getValue())));
            }
        }
        return sum;
    }

}
