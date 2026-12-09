package com.campus.client.presentation.frame;

import com.campus.client.core.AppContext;
import com.campus.client.core.AppState;

import javax.swing.*;
import java.awt.*;


// Temporary startup window for Phase 1 validation.
public final class StartupFrame extends JFrame {

    public StartupFrame(AppContext context) {

        super("CampusClient");

        if (context == null) {
            throw new IllegalArgumentException(
                    "AppContext must not be null.");
        }

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(620, 320));
        setLocationRelativeTo(null);

        JPanel content = new JPanel(
                new BorderLayout(12, 12));

        content.setBorder(
                BorderFactory.createEmptyBorder(
                        28, 32, 28, 32));

        JLabel title = new JLabel(
                "CampusClient", SwingConstants.CENTER);

        title.setFont(
                title.getFont().deriveFont(
                        Font.BOLD, 28f));

        String connectionText = "Server endpoint: "
                + context.getClientConfig().getServerHost()
                + ":"
                + context.getClientConfig().getServerPort();

        JLabel endpoint = new JLabel(
                connectionText, SwingConstants.CENTER);

        JLabel status = new JLabel(
                "Phase 1 foundation initialized — "
                        + "network connection not started.",
                SwingConstants.CENTER);

        JPanel center = new JPanel(
                new BorderLayout(8, 18));

        center.add(title, BorderLayout.NORTH);
        center.add(endpoint, BorderLayout.CENTER);
        center.add(status, BorderLayout.SOUTH);

        JLabel footer = new JLabel(
                "TLS is mandatory. All operations will pass "
                        + "through CampusServer.",
                SwingConstants.CENTER);

        content.add(center, BorderLayout.CENTER);
        content.add(footer, BorderLayout.SOUTH);

        setContentPane(content);

        context.setAppState(AppState.DISCONNECTED);

        pack();
    }
}
