package dev.snippify;

import com.formdev.flatlaf.FlatDarkLaf;

import javax.swing.*;
import java.awt.*;

/**
 * Application entry point. Phase 1 intentionally starts with a small,
 * verifiable desktop shell before the snippet and keyboard services are added.
 */
public final class SnippifyApplication {
    private SnippifyApplication() {
    }

    public static void main(String[] args) {
        configureLookAndFeel();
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
        frame.setMinimumSize(new Dimension(820, 560));
        frame.setSize(1040, 700);
        frame.setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout(0, 24));
        root.setBorder(BorderFactory.createEmptyBorder(32, 36, 32, 36));

        JLabel brand = new JLabel("SNIPPIFY");
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 13f));

        JLabel headline = new JLabel("Your code, one shortcut away.");
        headline.setFont(headline.getFont().deriveFont(Font.BOLD, 30f));

        JLabel description = new JLabel(
                "A focused home for the snippets you use every day."
        );
        description.setForeground(UIManager.getColor("Label.disabled"));
        description.setFont(description.getFont().deriveFont(14f));

        JPanel intro = new JPanel();
        intro.setLayout(new BoxLayout(intro, BoxLayout.Y_AXIS));
        intro.setOpaque(false);
        intro.add(brand);
        intro.add(Box.createVerticalStrut(28));
        intro.add(headline);
        intro.add(Box.createVerticalStrut(10));
        intro.add(description);

        JPanel content = new JPanel(new GridBagLayout());
        content.setOpaque(false);
        JLabel status = new JLabel("The foundation is ready. Snippet management is next.");
        status.setFont(status.getFont().deriveFont(15f));
        status.setForeground(UIManager.getColor("Label.disabled"));
        content.add(status);

        root.add(intro, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);

        frame.setContentPane(root);
        frame.setVisible(true);
    }
}
