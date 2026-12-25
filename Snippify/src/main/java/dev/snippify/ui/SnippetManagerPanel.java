package dev.snippify.ui;

import dev.snippify.model.Snippet;
import dev.snippify.storage.SnippetRepository;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Main snippet library: search, filter, create, edit, favorite and delete.
 */
public final class SnippetManagerPanel extends JPanel {
    private final SnippetRepository repository = new SnippetRepository();
    private final DefaultListModel<Snippet> listModel = new DefaultListModel<>();
    private final JList<Snippet> snippetList = new JList<>(listModel);
    private final JTextField searchField = new JTextField();
    private final JComboBox<String> languageFilter =
            new JComboBox<>(new String[]{"All languages", "Java", "JavaScript", "TypeScript", "Python", "HTML", "CSS", "SQL", "C++", "C#", "Other"});
    private final JCheckBox favoritesOnly = new JCheckBox("Favorites only");
    private final JLabel countLabel = new JLabel("0 snippets");
    private final JLabel detailName = new JLabel("Select a snippet");
    private final JLabel detailMeta = new JLabel("Your saved code will appear here.");
    private final JTextArea preview = new JTextArea();
    private final JButton favoriteButton = new JButton("☆ Favorite");
    private final JButton editButton = new JButton("Edit");
    private final JButton deleteButton = new JButton("Delete");
    private List<Snippet> allSnippets = new ArrayList<>();

    public SnippetManagerPanel() {
        setLayout(new BorderLayout());
        setBackground(new Color(15, 18, 27));
        add(buildSidebar(), BorderLayout.WEST);
        add(buildWorkspace(), BorderLayout.CENTER);
        wireEvents();
        loadSnippets();
    }

    private JComponent buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout(0, 16));
        sidebar.setPreferredSize(new Dimension(330, 0));
        sidebar.setBackground(new Color(20, 24, 35));
        sidebar.setBorder(new EmptyBorder(24, 20, 20, 20));

        JLabel heading = new JLabel("Your snippets");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 19f));
        JLabel subheading = new JLabel("A tidy home for reusable code");
        subheading.setForeground(new Color(145, 155, 176));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(heading);
        top.add(Box.createVerticalStrut(5));
        top.add(subheading);
        top.add(Box.createVerticalStrut(18));

        searchField.putClientProperty("JTextField.placeholderText", "Search snippets or commands...");
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        top.add(searchField);
        top.add(Box.createVerticalStrut(10));

        languageFilter.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        top.add(languageFilter);
        top.add(Box.createVerticalStrut(6));
        favoritesOnly.setOpaque(false);
        favoritesOnly.setForeground(new Color(190, 198, 215));
        top.add(favoritesOnly);

        snippetList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        snippetList.setFixedCellHeight(72);
        snippetList.setCellRenderer(new SnippetCellRenderer());
        snippetList.setBackground(new Color(20, 24, 35));
        snippetList.setBorder(new EmptyBorder(4, 0, 4, 0));

        JScrollPane scroll = new JScrollPane(snippetList);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(new Color(20, 24, 35));

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        countLabel.setForeground(new Color(145, 155, 176));
        footer.add(countLabel, BorderLayout.WEST);
        JButton addButton = new JButton("+  New snippet");
        addButton.putClientProperty("JButton.buttonType", "roundRect");
        addButton.addActionListener(event -> createSnippet());
        footer.add(addButton, BorderLayout.SOUTH);

        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(scroll, BorderLayout.CENTER);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JComponent buildWorkspace() {
        JPanel workspace = new JPanel(new BorderLayout(0, 18));
        workspace.setBackground(new Color(15, 18, 27));
        workspace.setBorder(new EmptyBorder(30, 32, 28, 32));

        JPanel header = new JPanel(new BorderLayout(12, 8));
        header.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        detailName.setFont(detailName.getFont().deriveFont(Font.BOLD, 25f));
        detailMeta.setForeground(new Color(145, 155, 176));
        titles.add(detailName);
        titles.add(Box.createVerticalStrut(7));
        titles.add(detailMeta);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        favoriteButton.setEnabled(false);
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
        actions.add(favoriteButton);
        actions.add(editButton);
        actions.add(deleteButton);

        header.add(titles, BorderLayout.CENTER);
        header.add(actions, BorderLayout.EAST);

        preview.setEditable(false);
        preview.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        preview.setForeground(new Color(220, 228, 242));
        preview.setBackground(new Color(11, 14, 22));
        preview.setBorder(new EmptyBorder(18, 18, 18, 18));
        preview.setTabSize(4);
        JScrollPane codeScroll = new JScrollPane(preview);
        codeScroll.setBorder(BorderFactory.createLineBorder(new Color(42, 49, 66)));
        codeScroll.getViewport().setBackground(new Color(11, 14, 22));

        JLabel codeLabel = new JLabel("CODE PREVIEW");
        codeLabel.setForeground(new Color(145, 155, 176));
        codeLabel.setFont(codeLabel.getFont().deriveFont(Font.BOLD, 11f));

        JPanel codePanel = new JPanel(new BorderLayout(0, 10));
        codePanel.setOpaque(false);
        codePanel.add(codeLabel, BorderLayout.NORTH);
        codePanel.add(codeScroll, BorderLayout.CENTER);

        JLabel hint = new JLabel("Tip: use a short command you can remember, like jmain or pclass.");
        hint.setForeground(new Color(120, 132, 155));
        hint.setBorder(new EmptyBorder(4, 0, 0, 0));

        workspace.add(header, BorderLayout.NORTH);
        workspace.add(codePanel, BorderLayout.CENTER);
        workspace.add(hint, BorderLayout.SOUTH);
        return workspace;
    }

    private void wireEvents() {
        snippetList.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) showSelectedSnippet();
        });
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { applyFilters(); }
            public void removeUpdate(DocumentEvent e) { applyFilters(); }
            public void changedUpdate(DocumentEvent e) { applyFilters(); }
        });
        languageFilter.addActionListener(event -> applyFilters());
        favoritesOnly.addActionListener(event -> applyFilters());

        favoriteButton.addActionListener(event -> toggleFavorite());
        editButton.addActionListener(event -> editSelected());
        deleteButton.addActionListener(event -> deleteSelected());
    }

    private void loadSnippets() {
        try {
            allSnippets = repository.findAll();
            applyFilters();
        } catch (SQLException exception) {
            showError("Could not load snippets", exception);
        }
    }

    private void applyFilters() {
        String query = searchField.getText().trim().toLowerCase();
        String language = (String) languageFilter.getSelectedItem();
        Snippet previouslySelected = snippetList.getSelectedValue();

        listModel.clear();
        for (Snippet snippet : allSnippets) {
            boolean matchesQuery = query.isEmpty()
                    || snippet.name().toLowerCase().contains(query)
                    || snippet.command().toLowerCase().contains(query)
                    || snippet.description().toLowerCase().contains(query)
                    || snippet.category().toLowerCase().contains(query);
            boolean matchesLanguage = language == null || language.equals("All languages")
                    || snippet.language().equalsIgnoreCase(language);
            boolean matchesFavorite = !favoritesOnly.isSelected() || snippet.favorite();
            if (matchesQuery && matchesLanguage && matchesFavorite) listModel.addElement(snippet);
        }

        countLabel.setText(listModel.size() + (listModel.size() == 1 ? " snippet" : " snippets"));
        if (previouslySelected != null) {
            for (int i = 0; i < listModel.size(); i++) {
                if (listModel.get(i).id().equals(previouslySelected.id())) {
                    snippetList.setSelectedIndex(i);
                    return;
                }
            }
        }
        if (!listModel.isEmpty()) snippetList.setSelectedIndex(0);
        else clearDetails();
    }

    private void showSelectedSnippet() {
        Snippet snippet = snippetList.getSelectedValue();
        boolean selected = snippet != null;
        favoriteButton.setEnabled(selected);
        editButton.setEnabled(selected);
        deleteButton.setEnabled(selected);
        if (!selected) {
            clearDetails();
            return;
        }
        detailName.setText(snippet.name());
        detailMeta.setText(snippet.language() + "  •  Command: " + snippet.command()
                + (snippet.shortcut().isBlank() ? "" : "  •  Shortcut: " + snippet.shortcut())
                + "  •  " + snippet.category());
        preview.setText(snippet.content());
        preview.setCaretPosition(0);
        favoriteButton.setText(snippet.favorite() ? "★ Favorited" : "☆ Favorite");
    }

    private void clearDetails() {
        detailName.setText("No snippets found");
        detailMeta.setText("Create a snippet or adjust your filters.");
        preview.setText("");
        favoriteButton.setEnabled(false);
        editButton.setEnabled(false);
        deleteButton.setEnabled(false);
    }

    private void createSnippet() {
        SnippetEditorDialog dialog = new SnippetEditorDialog(
                SwingUtilities.getWindowAncestor(this), null);
        dialog.setVisible(true);
        dialog.getSnippet().ifPresent(snippet -> saveSnippet(snippet));
    }

    private void editSelected() {
        Snippet selected = snippetList.getSelectedValue();
        if (selected == null) return;
        SnippetEditorDialog dialog = new SnippetEditorDialog(
                SwingUtilities.getWindowAncestor(this), selected);
        dialog.setVisible(true);
        dialog.getSnippet().ifPresent(snippet -> saveSnippet(snippet));
    }

    private void saveSnippet(Snippet snippet) {
        try {
            repository.save(snippet);
            loadSnippets();
            selectSnippet(snippet);
        } catch (SQLException exception) {
            String message = exception.getMessage() != null && exception.getMessage().contains("UNIQUE")
                    ? "That command is already assigned to another snippet."
                    : exception.getMessage();
            JOptionPane.showMessageDialog(this, message, "Could not save snippet",
                    JOptionPane.WARNING_MESSAGE);
        }
    }

    private void toggleFavorite() {
        Snippet selected = snippetList.getSelectedValue();
        if (selected == null) return;
        Snippet updated = new Snippet(selected.id(), selected.name(), selected.language(),
                selected.command(), selected.content(), selected.shortcut(), selected.description(),
                selected.category(), selected.enabled(), !selected.favorite());
        saveSnippet(updated);
    }

    private void deleteSelected() {
        Snippet selected = snippetList.getSelectedValue();
        if (selected == null) return;
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete \"" + selected.name() + "\"? This cannot be undone.",
                "Delete snippet", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        try {
            repository.delete(selected.id());
            loadSnippets();
        } catch (SQLException exception) {
            showError("Could not delete snippet", exception);
        }
    }

    private void selectSnippet(Snippet snippet) {
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).id().equals(snippet.id())) {
                snippetList.setSelectedIndex(i);
                return;
            }
        }
    }

    private void showError(String title, Exception exception) {
        JOptionPane.showMessageDialog(this, exception.getMessage(), title,
                JOptionPane.ERROR_MESSAGE);
    }

    private static final class SnippetCellRenderer extends JPanel implements ListCellRenderer<Snippet> {
        private final JLabel name = new JLabel();
        private final JLabel command = new JLabel();
        private final JLabel language = new JLabel();

        private SnippetCellRenderer() {
            setLayout(new BorderLayout(4, 5));
            setBorder(new EmptyBorder(10, 10, 10, 10));
            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            name.setFont(name.getFont().deriveFont(Font.BOLD, 13f));
            command.setForeground(new Color(145, 155, 176));
            language.setForeground(new Color(116, 190, 207));
            text.add(name);
            text.add(Box.createVerticalStrut(4));
            text.add(command);
            add(text, BorderLayout.CENTER);
            add(language, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends Snippet> list,
                Snippet value, int index, boolean selected, boolean focused) {
            name.setText((value.favorite() ? "★  " : "") + value.name());
            command.setText(value.command());
            language.setText(value.language());
            setBackground(selected ? new Color(39, 49, 68) : new Color(20, 24, 35));
            name.setForeground(selected ? Color.WHITE : new Color(222, 229, 241));
            command.setForeground(new Color(145, 155, 176));
            language.setForeground(new Color(116, 190, 207));
            return this;
        }
    }
}
