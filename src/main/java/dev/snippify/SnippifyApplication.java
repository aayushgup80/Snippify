package dev.snippify;

import com.formdev.flatlaf.FlatDarkLaf;
import dev.snippify.core.AppBootstrap;
import dev.snippify.ui.SnippetManagerPanel;

import javax.swing.*;
import java.awt.*;
import java.sql.SQLException;

/**
 * Snippify desktop application entry point.
 */
public final class SnippifyApplication {
    private SnippifyApplication() {
    }

    public static void main(String[] args) {
        configureLookAndFeel();
        try {
            AppBootstrap.initialize();
        } catch (SQLException exception) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(
                    null,
                    "Snippify could not initialize its local database.\n\n" + exception.getMessage(),
                    "Startup error",
                    JOptionPane.ERROR_MESSAGE
            ));
            return;
        }
        SwingUtilities.invokeLater(SnippifyApplication::showMainWindow);
    }

    private static void configureLookAndFeel() {
        try {
            FlatDarkLaf.setup();
        } catch (RuntimeException exception) {
            System.err.println("Could not apply FlatLaf; using the system look and feel.");
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception fallbackException) {
                fallbackException.printStackTrace(System.err);
            }
        }
    }

    private static void showMainWindow() {
        JFrame frame = new JFrame("Snippify");
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(900, 620));
        frame.setSize(1180, 760);
        frame.setLocationRelativeTo(null);
        frame.setContentPane(new SnippetManagerPanel());
        frame.setVisible(true);
    }
}
