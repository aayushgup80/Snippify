package dev.snippify.ui;

import dev.snippify.model.Snippet;
import dev.snippify.storage.SnippetRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Compact editor for creating and updating snippets.
 */
final class SnippetEditorDialog extends JDialog {
    private static final String[] FUNCTION_KEYS = {
            "None", "F1", "F2", "F3", "F4", "F5", "F6", "F7",
            "F8", "F9", "F10", "F11", "F12"
    };

    private final SnippetRepository repository = new SnippetRepository();
    private final JTextField name = new JTextField(25);
    private final JComboBox<String> language = new JComboBox<>(new String[]{
            "Java", "JavaScript", "TypeScript", "Python", "HTML", "CSS", "SQL", "C++", "C#", "Other"
    });
    private final JTextField command = new JTextField(18);
    private final JComboBox<String> shortcut = new JComboBox<>(FUNCTION_KEYS);
    private final JComboBox<String> category = new JComboBox<>();
    private final JTextField description = new JTextField(25);
    private final JTextArea content = new JTextArea(9, 45);
    private final Snippet original;
    private Snippet result;

    SnippetEditorDialog(Window owner, Snippet original) {
        super(owner, original == null ? "New snippet" : "Edit snippet",
                ModalityType.APPLICATION_MODAL);
        this.original = original;
        loadCategories();
        buildUi();
        if (original != null) populate();
        pack();
        setMinimumSize(new Dimension(590, 475));
        setSize(Math.max(getWidth(), 610), Math.min(Math.max(getHeight(), 490), 520));
        setLocationRelativeTo(owner);
    }

    Optional<Snippet> getSnippet() {
        return Optional.ofNullable(result);
    }

    private void loadCategories() {
        try {
            for (String value : repository.findCategories()) category.addItem(value);
            if (category.getItemCount() == 0) category.addItem("General");
        } catch (SQLException exception) {
            category.addItem("General");
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Could not load categories", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 9));
        root.setBorder(new EmptyBorder(14, 18, 14, 18));

        JPanel fields = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(3, 4, 3, 9);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        addField(fields, c, 0, "Name", name);
        addField(fields, c, 1, "Language", language);
        addField(fields, c, 2, "Command", command);
        addField(fields, c, 3, "Activation key", shortcut);

        JPanel categoryPanel = new JPanel();
        categoryPanel.setOpaque(false);
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.Y_AXIS));
        category.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        categoryPanel.add(category);
        JButton addCategory = new JButton("+ Add category");
        addCategory.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCategory.setMargin(new Insets(2, 8, 2, 8));
        addCategory.addActionListener(event -> createCategory());
        categoryPanel.add(Box.createVerticalStrut(3));
        categoryPanel.add(addCategory);
        addField(fields, c, 4, "Category", categoryPanel);
        addField(fields, c, 5, "Description", description);

        content.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        content.setTabSize(4);
        content.setLineWrap(false);
        JScrollPane codeScroll = new JScrollPane(content);
        codeScroll.setPreferredSize(new Dimension(550, 155));

        JPanel codePanel = new JPanel(new BorderLayout(0, 5));
        codePanel.add(new JLabel("Snippet content"), BorderLayout.NORTH);
        codePanel.add(codeScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        JButton cancel = new JButton("Cancel");
        JButton save = new JButton("Save snippet");
        save.putClientProperty("JButton.buttonType", "roundRect");
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save());
        actions.add(cancel);
        actions.add(save);

        root.add(fields, BorderLayout.NORTH);
        root.add(codePanel, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(save);
    }

    private void addField(JPanel panel, GridBagConstraints c, int row,
                          String label, JComponent component) {
        c.gridy = row;
        c.gridx = 0;
        c.weightx = 0;
        panel.add(new JLabel(label), c);
        c.gridx = 1;
        c.weightx = 1;
        panel.add(component, c);
    }

    private void createCategory() {
        String value = JOptionPane.showInputDialog(this, "Enter a category name:",
                "Add category", JOptionPane.PLAIN_MESSAGE);
        if (value == null) return;
        String normalized = value.trim();
        if (normalized.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Category name cannot be blank.",
                    "Invalid category", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            repository.addCategory(normalized);
            refreshCategories(normalized);
        } catch (SQLException exception) {
            if (exception.getMessage() != null && exception.getMessage().contains("UNIQUE")) {
                JOptionPane.showMessageDialog(this, "That category already exists.",
                        "Duplicate category", JOptionPane.INFORMATION_MESSAGE);
                refreshCategories(normalized);
            } else {
                JOptionPane.showMessageDialog(this, exception.getMessage(),
                        "Could not add category", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void refreshCategories(String selected) {
        try {
            category.removeAllItems();
            for (String value : repository.findCategories()) category.addItem(value);
            category.setSelectedItem(selected);
        } catch (SQLException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Could not refresh categories", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void populate() {
        name.setText(original.name());
        language.setSelectedItem(original.language());
        command.setText(original.command());
        shortcut.setSelectedItem(original.shortcut().isBlank() ? "None" : original.shortcut());
        category.setSelectedItem(original.category());
        description.setText(original.description());
        content.setText(original.content());
        content.setCaretPosition(0);
    }

    private void save() {
        String snippetName = name.getText().trim();
        String snippetCommand = command.getText().trim();
        String snippetContent = content.getText();
        if (snippetName.isEmpty() || snippetCommand.isEmpty() || snippetContent.isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Name, command, and snippet content are required.",
                    "Missing information", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String selectedShortcut = (String) shortcut.getSelectedItem();
        if (selectedShortcut == null || selectedShortcut.equals("None")) selectedShortcut = "";

        try {
            result = new Snippet(
                    original == null ? java.util.UUID.randomUUID() : original.id(),
                    snippetName,
                    (String) language.getSelectedItem(),
                    snippetCommand,
                    snippetContent,
                    selectedShortcut,
                    description.getText().trim(),
                    category.getSelectedItem() == null ? "General" : category.getSelectedItem().toString(),
                    original == null || original.enabled(),
                    original != null && original.favorite()
            );
            dispose();
        } catch (IllegalArgumentException exception) {
            JOptionPane.showMessageDialog(this, exception.getMessage(),
                    "Invalid snippet", JOptionPane.WARNING_MESSAGE);
        }
    }
}
