package dev.snippify.ui;

import dev.snippify.model.Snippet;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Optional;

/**
 * Focused editor dialog for creating and updating a snippet.
 */
final class SnippetEditorDialog extends JDialog {
    private final JTextField name = new JTextField(28);
    private final JComboBox<String> language = new JComboBox<>(new String[]{
            "Java", "JavaScript", "TypeScript", "Python", "HTML", "CSS", "SQL", "C++", "C#", "Other"
    });
    private final JTextField command = new JTextField(20);
    private final JTextField shortcut = new JTextField(20);
    private final JTextField category = new JTextField("General", 20);
    private final JTextField description = new JTextField(28);
    private final JTextArea content = new JTextArea(14, 50);
    private final Snippet original;
    private Snippet result;

    SnippetEditorDialog(Window owner, Snippet original) {
        super(owner, original == null ? "New snippet" : "Edit snippet",
                ModalityType.APPLICATION_MODAL);
        this.original = original;
        buildUi();
        if (original != null) populate();
        pack();
        setMinimumSize(new Dimension(650, 570));
        setLocationRelativeTo(owner);
    }

    Optional<Snippet> getSnippet() {
        return Optional.ofNullable(result);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(20, 22, 18, 22));

        JPanel fields = new JPanel(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 4, 5, 10);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 0;

        addField(fields, c, 0, "Name", name);
        addField(fields, c, 1, "Language", language);
        addField(fields, c, 2, "Command", command);
        addField(fields, c, 3, "Activation shortcut", shortcut);
        addField(fields, c, 4, "Category", category);
        addField(fields, c, 5, "Description", description);

        content.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        content.setTabSize(4);
        content.setLineWrap(false);
        JScrollPane codeScroll = new JScrollPane(content);
        codeScroll.setPreferredSize(new Dimension(580, 220));

        JPanel codePanel = new JPanel(new BorderLayout(0, 6));
        codePanel.add(new JLabel("Snippet content"), BorderLayout.NORTH);
        codePanel.add(codeScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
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

    private void populate() {
        name.setText(original.name());
        language.setSelectedItem(original.language());
        command.setText(original.command());
        shortcut.setText(original.shortcut());
        category.setText(original.category());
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

        try {
            result = new Snippet(
                    original == null ? java.util.UUID.randomUUID() : original.id(),
                    snippetName,
                    (String) language.getSelectedItem(),
                    snippetCommand,
                    snippetContent,
                    shortcut.getText().trim(),
                    description.getText().trim(),
                    category.getText().trim().isEmpty() ? "General" : category.getText().trim(),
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
