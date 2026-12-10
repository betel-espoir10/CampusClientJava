package com.campus.client;


import com.campus.client.config.ClientConfig;
import com.campus.client.core.AppContext;
import com.campus.client.presentation.Presentation;
import com.campus.client.presentation.frame.StartupFrame;

import javax.swing.*;

// Application entry point for CampusClient.
public class Main {

    private Main() {
        // Prevent instantiation.
    }

    public static void main(String[] args) {
        try {
            ClientConfig config = ClientConfig.fromEnvironment();
            AppContext context = new AppContext(config);

            SwingUtilities.invokeLater(() -> {
                try {
                    UIManager.setLookAndFeel(
                            UIManager.getSystemLookAndFeelClassName());
                } catch (Exception exception) {
                    System.err.println(
                            "Unable to apply system look and feel: "
                                    + exception.getMessage());
                }

                Presentation presentation = new Presentation(context);
                presentation.start();
            });

        } catch (RuntimeException exception) {
            System.err.println(
                    "CampusClient could not start: "
                            + exception.getMessage());
            exception.printStackTrace();
        }
    }
}
