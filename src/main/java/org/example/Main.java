package org.example;

import org.example.database.H2PricebookDatabase;
import org.example.view.SwingRegisterView;

public class Main {
    public static void main(String[] args) {
        // Initialize the H2 database
        H2PricebookDatabase.initialize();

        // Create the Swing view
        SwingRegisterView registerView = new SwingRegisterView();
    }
}