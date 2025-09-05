package org.example.model;

import java.math.BigDecimal;
import java.util.ArrayList;

public class VirtualJournal {
    private final ArrayList<String> journal = new ArrayList<>();

    public void startTransaction() {
        System.out.println("\n> START OF TRANSACTION");
    }

    public void endTransaction(BigDecimal total, BigDecimal amountPaid, BigDecimal changeDue) {
        System.out.println("> TRANSACTION FINALIZED:");
        System.out.printf("\t\tTOTAL:\t\t\t$%s%n", total);
        System.out.printf("\t\tAMOUNT PAID:\t$%s%n", amountPaid);
        System.out.printf("\t\tCHANGE:\t\t\t$%s%n", changeDue);
        System.out.println("> END OF TRANSACTION");
    }

    public void printScanSuccess(Item item, String inputType) {
        System.out.printf("> NEW ITEM ADDED (%s): %s - $%s%n", inputType, item.getDescription(), item.getPrice());
    }

    public void printRemovedOneItem(Item item) {
        System.out.printf("> REMOVED ONE ITEM: %s - $%s%n", item.getDescription(), item.getPrice());
    }

    public void printRunningTotal(BigDecimal runningTotal) {
        System.out.printf("> RUNNING TOTAL: $%s%n", runningTotal);
    }

    public void printError(String message) {
        System.out.printf("> ERROR: %s%n", message);
    }

}
