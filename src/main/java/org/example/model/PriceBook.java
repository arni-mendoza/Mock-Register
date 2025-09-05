package org.example.model;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;


public class PriceBook {
    private final Map<String, Item> items;

    public PriceBook() {
        this.items = seed();
    }

    public Item findByBarcode(String barcode) {
        return items.get(barcode);
    }

    public Map<String, Item> asMap() {
        return Collections.unmodifiableMap(items);
    }

    private Map<String, Item> seed() {
        Map<String, Item> m = new HashMap<>();
        String resourcePath = "/data/pricebook.tsv";
        InputStream in = PriceBook.class.getResourceAsStream(resourcePath);
        if (in == null) {
            // Resource not found; return empty map (or consider throwing an exception/logging)
            System.out.println("Resource not found: " + resourcePath);
            return m;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] parts = line.split("\\t");
                if (parts.length < 3) continue; // skip malformed lines
                String barcode = parts[0].trim();
                String description = parts[1].trim();
                String priceStr = parts[2].trim();
                if (barcode.isEmpty() || description.isEmpty() || priceStr.isEmpty()) continue;
                try {
                    BigDecimal price = new BigDecimal(priceStr);
                    m.put(barcode, new Item(barcode, description, price));
                } catch (NumberFormatException ignored) {
                    // skip lines with invalid price
                }
            }
        } catch (Exception ignored) {
            // If reading fails, return what we have (possibly empty)
        }
        return m;

    }

}
