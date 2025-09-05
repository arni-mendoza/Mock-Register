package org.example.controller;
import org.example.database.H2PricebookDatabase;
import org.example.model.*;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.Map;

public class Register {
    private final Basket basket;
    private final PriceBook pricebook = new PriceBook();
    private final VirtualJournal virtualJournal = new VirtualJournal();

    public Register() {
        this.basket = new Basket();
    }

    public void start() {
        virtualJournal.startTransaction();
    }

    public Map<String, Integer> getBasketQuantities() {
        return basket.getQuantitiesView();
    }

    public BigDecimal getRunningTotal() {
        return basket.total(pricebook);
    }

    public Item addItemToBasket(String barcode, String inputType) {
        Item item = this.queryItemByBarcode(barcode);

        if (item == null) {
            virtualJournal.printError("Unknown barcode: " + barcode);
        }

        else {
            basket.add(item.getBarcode());
            virtualJournal.printScanSuccess(item, inputType);
            virtualJournal.printRunningTotal(basket.total(pricebook));
        }

        return item;
    }

    public void removeOneFromBasket(String barcode) {
        basket.removeOne(barcode);
        Item removedItem = pricebook.findByBarcode(barcode);
        virtualJournal.printRemovedOneItem(removedItem);
        virtualJournal.printRunningTotal(basket.total(pricebook));
    }

    public void finalizeTransaction(BigDecimal amountPaid, BigDecimal changeDue) {
        virtualJournal.endTransaction(basket.total(pricebook), amountPaid, changeDue);
    }

    public void printError(String message) {
        virtualJournal.printError(message);
    }

    /**
     * Queries the H2 in-memory PRICEBOOK table for a single barcode.
     * Returns a mapped Item if found; otherwise returns null.
     */
    public Item queryItemByBarcode(String barcode) {
        if (barcode == null) return null;
        String code = barcode.trim();
        if (code.isEmpty()) return null;

        try (Connection conn = H2PricebookDatabase.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT BARCODE, DESCRIPTION, PRICE FROM PRICEBOOK WHERE BARCODE = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String desc = rs.getString("DESCRIPTION");
                    BigDecimal price = rs.getBigDecimal("PRICE");
                    return new Item(code, desc, price);
                }
            }
        } catch (Exception e) {
            virtualJournal.printError("DB query failed (" + e.getMessage() + ")");
        }
        return null;
    }

}
