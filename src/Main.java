import com.github.kwhat.jnativehook.GlobalScreen;
import com.github.kwhat.jnativehook.NativeHookException;
import com.github.kwhat.jnativehook.keyboard.NativeKeyEvent;
import com.github.kwhat.jnativehook.keyboard.NativeKeyListener;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Snippify - standalone Windows-friendly snippet manager and text expander.
 * Requires JDK 17+ and JNativeHook 2.2.2 (downloaded by Run-Snippify.bat).
 */
public final class Main extends JFrame implements NativeKeyListener {
    private static final Color BG = new Color(9, 12, 24);
    private static final Color PANEL = new Color(17, 23, 42);
    private static final Color PANEL_2 = new Color(22, 30, 53);
    private static final Color FIELD = new Color(8, 13, 28);
    private static final Color CYAN = new Color(42, 220, 232);
    private static final Color CYAN_DARK = new Color(18, 113, 139);
    private static final Color TEXT = new Color(235, 242, 255);
    private static final Color MUTED = new Color(143, 158, 187);
    private static final Color BORDER = new Color(42, 65, 91);
    private static final Path STORE = Paths.get(System.getProperty("user.home"), ".snippify", "snippets.properties");
    private static final String[] LANGUAGES = {"Auto Detect", "Plain Text", "Java", "Python", "JavaScript",
            "TypeScript", "C++", "C#", "HTML / XML", "JSON", "SQL", "CSS", "PHP", "Kotlin", "Rust", "Go", "Shell Script"};
    private static final String[] FUNCTION_KEYS = {"F6", "F7", "F8", "F9", "F10", "F11", "F12"};
    private static final String[] ACTIVATION_KEYS = createActivationKeys();

    private static String[] createActivationKeys() {
        ArrayList<String> keys = new ArrayList<>();
        for (String function : FUNCTION_KEYS) keys.add(function);
        for (String modifier : new String[]{"Ctrl", "Alt", "Shift"}) {
            for (String function : FUNCTION_KEYS) keys.add(modifier + " + " + function);
        }
        return keys.toArray(new String[0]);
    }

    private final Properties data = new Properties();
    private final LinkedHashMap<String, Snippet> snippets = new LinkedHashMap<>();
    private final LinkedHashSet<String> categories = new LinkedHashSet<>();
    private final DefaultListModel<Snippet> listModel = new DefaultListModel<>();
    private final JList<Snippet> snippetList = new JList<>(listModel);
    private final JTextField search = new JTextField();
    private final JTextField name = new JTextField();
    private final JTextField command = new JTextField();
    private final JComboBox<String> language = new JComboBox<>(LANGUAGES);
    private final JComboBox<String> activationKey = new JComboBox<>(ACTIVATION_KEYS);
    private final JComboBox<String> category = new JComboBox<>();
    private final JTextArea expansion = new JTextArea(12, 40);
    private final JTextArea description = new JTextArea(2, 40);
    private final JCheckBox enabled = new JCheckBox("Enabled", true);
    private final JCheckBox caseSensitive = new JCheckBox("Case-sensitive command");
    private final JCheckBox favorite = new JCheckBox("Favorite");
    private final JLabel detected = new JLabel("Language detected: Plain Text");
    private final JLabel status = new JLabel("Starting keyboard listener…");
    private final JLabel count = new JLabel("0 snippets");
    private final JButton monitorButton = new JButton("Pause listener");
    private final JComboBox<String> insertionMode = new JComboBox<>(new String[]{"Clipboard", "Simulated typing"});
    private final JSlider typingSpeed = new JSlider(1, 40, 5);
    private final JLabel speedLabel = new JLabel("Speed 5 ms");
    private final StringBuilder typed = new StringBuilder();
    private Robot robot;
    private volatile boolean injecting;
    private volatile boolean monitoring = true;
    private boolean ctrlDown;
    private boolean altDown;
    private boolean shiftDown;
    private boolean loading;
    private String editingId;
    private Rectangle previousBounds;
    private JWindow widget;
    private boolean widgetMode;

    private static final class Snippet {
        String id, name, command, language, activationKey, category, description, expansion;
        boolean enabled, caseSensitive, favorite;
        Snippet(String id, String name, String command, String language, String activationKey,
                String category, String description, String expansion,
                boolean enabled, boolean caseSensitive, boolean favorite) {
            this.id=id; this.name=name; this.command=command; this.language=language;
            this.activationKey=activationKey; this.category=category; this.description=description;
            this.expansion=expansion; this.enabled=enabled; this.caseSensitive=caseSensitive;
            this.favorite=favorite;
        }
    }

    public Main() {
        super("Snippify");
        loadData();
        buildUi();
        setupKeyboardHook();
        refreshList();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { shutdown(); }
        });
    }

    private void buildUi() {
        setSize(980, 650);
        setMinimumSize(new Dimension(900, 620));
        setLocationRelativeTo(null);
        setIconImage(createLogoImage());
        getContentPane().setBackground(BG);
        setLayout(new BorderLayout(0, 0));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(20, 24, 14, 24));
        JPanel brand = new JPanel(new BorderLayout(11, 0));
        brand.setOpaque(false);
        brand.add(new BrandLogo(48), BorderLayout.WEST);
        JPanel brandText = new JPanel();
        brandText.setOpaque(false);
        brandText.setLayout(new BoxLayout(brandText, BoxLayout.Y_AXIS));
        JLabel title = new JLabel("Snippify");
        title.setForeground(CYAN);
        title.setFont(new Font("Segoe UI", Font.BOLD, 29));
        JLabel subtitle = new JLabel("Your code. One shortcut away.");
        subtitle.setForeground(MUTED);
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        brandText.add(title); brandText.add(Box.createVerticalStrut(2)); brandText.add(subtitle);
        brand.add(brandText, BorderLayout.CENTER);
        JPanel headActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 4));
        headActions.setOpaque(false);
        JLabel insertLabel = new JLabel("INSERT");
        insertLabel.setForeground(MUTED);
        insertLabel.setFont(new Font("Segoe UI", Font.BOLD, 9));
        styleCombo(insertionMode);
        insertionMode.setPreferredSize(new Dimension(125, 31));
        typingSpeed.setOpaque(false);
        typingSpeed.setPreferredSize(new Dimension(82, 24));
        typingSpeed.setToolTipText("Simulated typing delay per character");
        speedLabel.setForeground(MUTED);
        speedLabel.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        monitorButton.setText("Pause listener");
        styleButton(monitorButton, false);
        monitorButton.addActionListener(e -> toggleMonitoring());
        insertionMode.addActionListener(e -> saveData());
        typingSpeed.addChangeListener(e -> {
            speedLabel.setText("Speed " + typingSpeed.getValue() + " ms");
            if (!typingSpeed.getValueIsAdjusting()) saveData();
        });
        JButton widgetButton = makeButton("Minimise to widget", false);
        widgetButton.addActionListener(e -> minimiseToWidget());
        headActions.add(insertLabel);
        headActions.add(insertionMode);
        headActions.add(speedLabel);
        headActions.add(typingSpeed);
        headActions.add(monitorButton);
        headActions.add(widgetButton);
        header.add(brand, BorderLayout.WEST);
        header.add(headActions, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(0, 20, 14, 20));
        body.add(buildLibrary(), BorderLayout.WEST);
        body.add(buildEditor(), BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(0, 24, 15, 24));
        status.setForeground(new Color(103, 220, 183));
        status.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        JLabel privacy = new JLabel("Local only  •  Keystroke buffer is temporary");
        privacy.setForeground(MUTED);
        privacy.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        footer.add(status, BorderLayout.WEST);
        footer.add(privacy, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);
    }

    private JPanel buildLibrary() {
        RoundedPanel panel = new RoundedPanel(PANEL, 20);
        panel.setLayout(new BorderLayout(0, 12));
        panel.setBorder(new EmptyBorder(16, 15, 15, 15));
        panel.setPreferredSize(new Dimension(280, 0));

        JLabel heading = new JLabel("Your snippets");
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 17));
        JLabel sub = new JLabel("Reusable code, neatly organised");
        sub.setForeground(MUTED);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 10));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(heading); top.add(Box.createVerticalStrut(3)); top.add(sub);
        top.add(Box.createVerticalStrut(14));
        search.setToolTipText("Search by name, command, language or category");
        styleField(search);
        search.putClientProperty("JTextField.placeholderText", "Search snippets…");
        top.add(search);

        snippetList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        snippetList.setFixedCellHeight(62);
        snippetList.setBackground(PANEL);
        snippetList.setForeground(TEXT);
        snippetList.setCellRenderer(new SnippetRenderer());
        JScrollPane listScroll = new JScrollPane(snippetList);
        listScroll.setBorder(BorderFactory.createEmptyBorder());
        listScroll.getViewport().setBackground(PANEL);
        listScroll.getVerticalScrollBar().setUnitIncrement(14);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        count.setForeground(MUTED);
        count.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        JButton fresh = makeButton("+  New snippet", true);
        fresh.addActionListener(e -> clearEditor());
        bottom.add(count, BorderLayout.NORTH);
        bottom.add(fresh, BorderLayout.SOUTH);

        panel.add(top, BorderLayout.NORTH);
        panel.add(listScroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshList(); }
            public void removeUpdate(DocumentEvent e) { refreshList(); }
            public void changedUpdate(DocumentEvent e) { refreshList(); }
        });
        snippetList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) loadSelected();
        });
        return panel;
    }

    private JPanel buildEditor() {
        RoundedPanel panel = new RoundedPanel(PANEL, 20);
        panel.setLayout(new BorderLayout(0, 10));
        panel.setBorder(new EmptyBorder(16, 18, 14, 18));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        JLabel heading = new JLabel("Snippet editor");
        heading.setForeground(TEXT);
        heading.setFont(new Font("Segoe UI", Font.BOLD, 17));
        JLabel hint = new JLabel("Create  •  customise  •  expand");
        hint.setForeground(MUTED);
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        titleRow.add(heading, BorderLayout.WEST);
        titleRow.add(hint, BorderLayout.EAST);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        addField(fields, c, 0, 0, "SNIPPET NAME", name);
        addField(fields, c, 1, 0, "COMMAND", command);
        styleCombo(language); styleCombo(activationKey); styleCombo(category);
        addField(fields, c, 0, 1, "LANGUAGE", language);
        addField(fields, c, 1, 1, "ACTIVATION KEY", activationKey);

        JPanel categoryPanel = new JPanel();
        categoryPanel.setOpaque(false);
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.Y_AXIS));
        category.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        categoryPanel.add(category);
        JButton addCategory = makeButton("+ Add category", false);
        addCategory.setAlignmentX(Component.LEFT_ALIGNMENT);
        addCategory.setMaximumSize(new Dimension(150, 29));
        addCategory.addActionListener(e -> addCategory());
        categoryPanel.add(Box.createVerticalStrut(5));
        categoryPanel.add(addCategory);
        addField(fields, c, 0, 2, "CATEGORY", categoryPanel);

        JPanel toggles = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 7));
        toggles.setOpaque(false);
        styleCheck(enabled); styleCheck(caseSensitive); styleCheck(favorite);
        toggles.add(enabled); toggles.add(caseSensitive); toggles.add(favorite);
        c.gridx=1; c.gridy=2; c.gridwidth=1; c.weightx=1;
        fields.add(toggles, c);

        styleArea(description, 11);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        JScrollPane notes = new JScrollPane(description,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        notes.setPreferredSize(new Dimension(500, 82));
        notes.setMinimumSize(new Dimension(200, 82));
        styleScroll(notes);
        addWideField(fields, c, 0, 3, "DESCRIPTION", notes);

        JPanel codeHeader = new JPanel(new BorderLayout());
        codeHeader.setOpaque(false);
        JLabel codeLabel = smallLabel("EXPANSION TEXT");
        detected.setForeground(CYAN);
        detected.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        codeHeader.add(codeLabel, BorderLayout.WEST);
        codeHeader.add(detected, BorderLayout.EAST);

        styleArea(expansion, 13);
        expansion.setTabSize(4);
        expansion.setLineWrap(false);
        JScrollPane codeScroll = new JScrollPane(expansion);
        // Keep a real editing surface even when GridBag's preferred sizes change.
        codeScroll.setPreferredSize(new Dimension(400, 230));
        codeScroll.setMinimumSize(new Dimension(300, 130));
        expansion.setMinimumSize(new Dimension(280, 110));
        styleScroll(codeScroll);
        expansion.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { detect(); }
            public void removeUpdate(DocumentEvent e) { detect(); }
            public void changedUpdate(DocumentEvent e) { detect(); }
        });

        JPanel code = new JPanel(new BorderLayout(0, 7));
        code.setOpaque(false);
        code.setMinimumSize(new Dimension(300, 145));
        code.add(codeHeader, BorderLayout.NORTH);
        code.add(codeScroll, BorderLayout.CENTER);

        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
        left.setOpaque(false);
        JButton delete = makeButton("Delete", false);
        JButton duplicate = makeButton("Duplicate", false);
        JButton copy = makeButton("Copy code", false);
        delete.addActionListener(e -> deleteSelected());
        duplicate.addActionListener(e -> duplicateSelected());
        copy.addActionListener(e -> copyExpansion());
        left.add(delete); left.add(duplicate); left.add(copy);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 7, 0));
        right.setOpaque(false);
        JButton clear = makeButton("Clear", false);
        JButton save = makeButton("Save snippet", true);
        clear.addActionListener(e -> clearEditor());
        save.addActionListener(e -> saveEditor());
        right.add(clear); right.add(save);
        actions.add(left, BorderLayout.WEST);
        actions.add(right, BorderLayout.EAST);

        JPanel center = new JPanel(new BorderLayout(0, 9));
        center.setOpaque(false);
        // The form stays compact at the top; the expansion editor owns the
        // remaining vertical space and cannot collapse to a 1–2 px strip.
        fields.setMinimumSize(new Dimension(300, 235));
        fields.setPreferredSize(new Dimension(560, 285));
        center.add(fields, BorderLayout.NORTH);
        center.add(code, BorderLayout.CENTER);

        panel.add(titleRow, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        refreshCategories("General");
        return panel;
    }

    private void addField(JPanel panel, GridBagConstraints c, int x, int y, String title, JComponent field) {
        JPanel wrap = new JPanel(new BorderLayout(0, 5));
        wrap.setOpaque(false);
        wrap.add(smallLabel(title), BorderLayout.NORTH);
        if (field instanceof JTextField) styleField((JTextField) field);
        wrap.add(field, BorderLayout.CENTER);
        int controlHeight = field instanceof JPanel ? 68 : Math.max(36, field.getPreferredSize().height);
        wrap.setPreferredSize(new Dimension(220, controlHeight + 20));
        wrap.setMinimumSize(new Dimension(120, controlHeight + 20));
        c.gridx=x; c.gridy=y; c.gridwidth=1; c.weightx=1; c.weighty=0;
        panel.add(wrap, c);
    }

    private void addWideField(JPanel panel, GridBagConstraints c, int x, int y, String title, JComponent field) {
        JPanel wrap = new JPanel(new BorderLayout(0, 5));
        wrap.setOpaque(false);
        wrap.add(smallLabel(title), BorderLayout.NORTH);
        wrap.add(field, BorderLayout.CENTER);
        int height = Math.max(82, field.getPreferredSize().height + 20);
        wrap.setPreferredSize(new Dimension(440, height));
        wrap.setMinimumSize(new Dimension(200, height));
        c.gridx = x; c.gridy = y; c.gridwidth = 2; c.weightx = 1; c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        panel.add(wrap, c);
        c.gridwidth = 1;
    }

    private JLabel smallLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(new Color(116, 191, 208));
        label.setFont(new Font("Segoe UI", Font.BOLD, 9));
        return label;
    }

    private void styleField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        field.setForeground(TEXT);
        field.setBackground(FIELD);
        field.setCaretColor(CYAN);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true), new EmptyBorder(7, 10, 7, 10)));
        // Single-line fields scroll horizontally with the caret, while this
        // fixed control height prevents GridBag from flattening them.
        field.setPreferredSize(new Dimension(220, 38));
        field.setMinimumSize(new Dimension(140, 38));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setToolTipText("Single-line field — use Home/End or arrow keys to scroll through long text");
    }

    private void styleArea(JTextArea area, int size) {
        area.setFont(new Font("Consolas", Font.PLAIN, size));
        area.setForeground(TEXT);
        area.setBackground(FIELD);
        area.setCaretColor(CYAN);
        area.setSelectionColor(new Color(31, 83, 115));
        area.setSelectedTextColor(Color.WHITE);
        area.setBorder(new EmptyBorder(9, 10, 9, 10));
    }

    private void styleScroll(JScrollPane scroll) {
        scroll.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        scroll.getViewport().setBackground(FIELD);
    }

    private void styleCombo(JComboBox<String> combo) {
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        combo.setForeground(TEXT);
        combo.setBackground(PANEL_2);
        combo.setOpaque(true);
        combo.setFocusable(false);
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                new EmptyBorder(2, 5, 2, 5)));
        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                    int index, boolean selected, boolean focus) {
                JLabel item = (JLabel) super.getListCellRendererComponent(list, value, index, selected, focus);
                item.setOpaque(true);
                item.setFont(new Font("Segoe UI", Font.PLAIN, 12));
                item.setForeground(selected ? Color.WHITE : TEXT);
                item.setBackground(selected ? new Color(25, 91, 112) : PANEL_2);
                item.setBorder(new EmptyBorder(5, 7, 5, 7));
                return item;
            }
        });
        combo.setMaximumRowCount(12);
    }

    private void styleCheck(JCheckBox box) {
        box.setForeground(new Color(203, 215, 236));
        box.setBackground(PANEL);
        box.setOpaque(false);
        box.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        box.setFocusPainted(false);
    }

    private JButton makeButton(String text, boolean primary) {
        JButton button = new JButton(text);
        styleButton(button, primary);
        return button;
    }

    private void styleButton(JButton button, boolean primary) {
        button.setFont(new Font("Segoe UI", Font.BOLD, 11));
        button.setForeground(primary ? new Color(5, 19, 31) : TEXT);
        button.setBackground(primary ? CYAN : PANEL_2);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(new EmptyBorder(8, 13, 8, 13));
        button.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent comp) {
                AbstractButton b = (AbstractButton) comp;
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = primary ? CYAN : PANEL_2;
                if (!b.isEnabled()) base = new Color(47, 55, 72);
                else if (b.getModel().isPressed()) base = primary ? new Color(25, 177, 194) : new Color(39, 57, 81);
                else if (b.getModel().isRollover()) base = primary ? new Color(103, 239, 244) : new Color(36, 52, 76);
                g2.setColor(base);
                g2.fillRoundRect(0, 0, comp.getWidth(), comp.getHeight(), 13, 13);
                g2.dispose();
                super.paint(g, comp);
            }
        });
        button.setRolloverEnabled(true);
    }

    private void addCategory() {
        String value = JOptionPane.showInputDialog(this, "Name your new category:", "Add category",
                JOptionPane.PLAIN_MESSAGE);
        if (value == null) return;
        value = value.trim();
        if (value.isEmpty()) { message("Category name cannot be empty.", "Invalid category"); return; }
        String existing = findCategory(value);
        if (existing != null) {
            category.setSelectedItem(existing);
            message("That category already exists. It has been selected.", "Category exists");
            return;
        }
        categories.add(value);
        saveData();
        refreshCategories(value);
        status.setText("Category added: " + value);
    }

    private String findCategory(String value) {
        for (String item : categories) if (item.equalsIgnoreCase(value)) return item;
        return null;
    }

    private void refreshCategories(String selected) {
        category.removeAllItems();
        ArrayList<String> sorted = new ArrayList<>(categories);
        sorted.sort(String.CASE_INSENSITIVE_ORDER);
        for (String item : sorted) category.addItem(item);
        if (category.getItemCount() == 0) category.addItem("General");
        category.setSelectedItem(findCategory(selected) == null ? "General" : findCategory(selected));
    }

    private void clearEditor() {
        loading = true;
        editingId = null;
        snippetList.clearSelection();
        name.setText("");
        command.setText("");
        language.setSelectedItem("Auto Detect");
        activationKey.setSelectedItem("F6");
        refreshCategories("General");
        description.setText("");
        expansion.setText("");
        enabled.setSelected(true);
        caseSensitive.setSelected(false);
        favorite.setSelected(false);
        detected.setText("Language detected: Plain Text");
        loading = false;
        name.requestFocusInWindow();
        status.setText("New snippet");
    }

    private void loadSelected() {
        Snippet s = snippetList.getSelectedValue();
        if (s == null || loading) return;
        loading = true;
        editingId = s.id;
        name.setText(s.name);
        command.setText(s.command);
        language.setSelectedItem(s.language);
        activationKey.setSelectedItem(Arrays.asList(ACTIVATION_KEYS).contains(s.activationKey) ? s.activationKey : "F6");
        refreshCategories(s.category);
        description.setText(s.description);
        expansion.setText(s.expansion);
        enabled.setSelected(s.enabled);
        caseSensitive.setSelected(s.caseSensitive);
        favorite.setSelected(s.favorite);
        detected.setText("Language detected: " + detectLanguage(s.expansion));
        loading = false;
        status.setText("Editing: " + s.name);
    }

    private void saveEditor() {
        String n = name.getText().trim();
        String cmd = command.getText().trim();
        String body = expansion.getText();
        if (n.isEmpty() || cmd.isEmpty() || body.isBlank()) {
            message("Name, command and expansion text are required.", "Missing information");
            return;
        }
        if (!cmd.matches("[A-Za-z0-9_]+")) {
            message("Use only letters, numbers and underscores in the command.", "Invalid command");
            return;
        }
        for (Snippet old : snippets.values()) {
            if (!old.id.equals(editingId) && old.command.equalsIgnoreCase(cmd)) {
                message("That command is already used by another snippet.", "Duplicate command");
                return;
            }
        }
        String selectedLanguage = String.valueOf(language.getSelectedItem());
        if ("Auto Detect".equals(selectedLanguage)) selectedLanguage = detectLanguage(body);
        language.setSelectedItem(selectedLanguage);
        String cat = category.getSelectedItem() == null ? "General" : category.getSelectedItem().toString();
        categories.add(cat);
        Snippet s = new Snippet(editingId == null ? UUID.randomUUID().toString() : editingId,
                n, cmd, selectedLanguage, String.valueOf(activationKey.getSelectedItem()),
                cat, description.getText().trim(), body, enabled.isSelected(),
                caseSensitive.isSelected(), favorite.isSelected());
        snippets.put(s.id, s);
        editingId = s.id;
        saveData();
        refreshList();
        selectById(s.id);
        status.setText("Saved successfully: " + s.name);
    }

    private void deleteSelected() {
        Snippet s = selectedSnippet();
        if (s == null) { message("Select a snippet to delete.", "Nothing selected"); return; }
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete \"" + s.name + "\"? This cannot be undone.",
                "Delete snippet", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) return;
        snippets.remove(s.id);
        saveData();
        clearEditor();
        refreshList();
        status.setText("Snippet deleted");
    }

    private void duplicateSelected() {
        Snippet s = selectedSnippet();
        if (s == null) { message("Select a snippet to duplicate.", "Nothing selected"); return; }
        editingId = null;
        snippetList.clearSelection();
        name.setText(s.name + " copy");
        command.setText(s.command + "_copy");
        status.setText("Duplicate ready — change its command, then save");
    }

    private void copyExpansion() {
        if (expansion.getText().isEmpty()) { message("There is no code to copy.", "Nothing to copy"); return; }
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(expansion.getText()), null);
        status.setText("Code copied to clipboard");
    }

    private Snippet selectedSnippet() {
        Snippet s = snippetList.getSelectedValue();
        if (s != null) return s;
        return editingId == null ? null : snippets.get(editingId);
    }

    private void refreshList() {
        String query = search.getText().trim().toLowerCase(Locale.ROOT);
        String selected = editingId;
        listModel.clear();
        ArrayList<Snippet> ordered = new ArrayList<>(snippets.values());
        ordered.sort(Comparator.comparing((Snippet s) -> !s.favorite)
                .thenComparing(s -> s.name, String.CASE_INSENSITIVE_ORDER));
        for (Snippet s : ordered) {
            String haystack = (s.name + " " + s.command + " " + s.language + " " + s.category + " " + s.description)
                    .toLowerCase(Locale.ROOT);
            if (query.isEmpty() || haystack.contains(query)) listModel.addElement(s);
        }
        count.setText(listModel.size() + (listModel.size() == 1 ? " snippet" : " snippets"));
        if (selected != null) selectById(selected);
    }

    private void selectById(String id) {
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).id.equals(id)) {
                snippetList.setSelectedIndex(i);
                snippetList.ensureIndexIsVisible(i);
                return;
            }
        }
    }

    private void detect() {
        if (!loading) detected.setText("Language detected: " + detectLanguage(expansion.getText()));
    }

    private String detectLanguage(String code) {
        String s = code == null ? "" : code.trim();
        String x = s.toLowerCase(Locale.ROOT);
        if (s.isEmpty()) return "Plain Text";
        if (x.startsWith("<!doctype html") || x.contains("<html") || (x.contains("</") && x.contains(">"))) return "HTML / XML";
        if ((x.startsWith("{") || x.startsWith("[")) && x.contains("\":")) return "JSON";
        if (x.matches("(?s).*(select\\s+.+\\s+from|insert\\s+into|create\\s+table|update\\s+\\w+\\s+set).*")) return "SQL";
        if (x.contains("<?php") || x.contains("$this->")) return "PHP";
        if (x.contains("#include") || x.contains("std::") || x.contains("cout <<")) return "C++";
        if (x.contains("using system;") || x.contains("console.writeline")) return "C#";
        if (x.contains("public static void main") || x.contains("system.out.")) return "Java";
        if (x.contains("fun ") && (x.contains("val ") || x.contains("var "))) return "Kotlin";
        if (x.contains("fn main()") || x.contains("let mut ")) return "Rust";
        if (x.contains("package main") || x.contains("func main(")) return "Go";
        if (x.startsWith("#!/bin/") || x.contains("echo ") || x.contains("export ")) return "Shell Script";
        if (x.startsWith("def ") || x.contains("elif ") || x.contains("if __name__")) return "Python";
        if (x.contains("interface ") && x.contains(":")) return "TypeScript";
        if (x.contains("function ") || x.contains("console.log") || x.contains("const ") || x.contains("=>")) return "JavaScript";
        if (x.contains("{") && x.contains("}") && (x.contains("color:") || x.contains("display:") || x.contains("margin:"))) return "CSS";
        return "Plain Text";
    }

    private void loadData() {
        categories.add("General");
        try {
            Files.createDirectories(STORE.getParent());
            if (Files.exists(STORE)) try (InputStream in = Files.newInputStream(STORE)) { data.load(in); }
            insertionMode.setSelectedItem(data.getProperty("settings.mode", "Clipboard"));
            try { typingSpeed.setValue(Math.max(1, Math.min(40, Integer.parseInt(data.getProperty("settings.speed", "5"))))); }
            catch (NumberFormatException ignored) { typingSpeed.setValue(5); }
            loadCurrentFormat();
            loadLegacyFormat();
            if (snippets.isEmpty()) {
                addDefaultSnippet("Print line", "sout", "Java", "System.out.println();");
                addDefaultSnippet("Java main method", "psvm", "Java",
                        "public static void main(String[] args) {\\n    \\n}");
                addDefaultSnippet("Print statement", "syso", "Java", "System.out.println();");
                saveData();
            }
            for (Snippet s : snippets.values()) categories.add(s.category);
            for (String key : data.stringPropertyNames()) {
                if (key.startsWith("category.")) categories.add(data.getProperty(key));
            }
        } catch (IOException ex) {
            System.err.println("Could not load Snippify data: " + ex.getMessage());
        }
    }

    private void addDefaultSnippet(String title, String cmd, String lang, String body) {
        String id = UUID.randomUUID().toString();
        snippets.put(id, new Snippet(id, title, cmd, lang, "F6", "General", "",
                body, true, false, false));
    }

    private void loadCurrentFormat() {
        Set<String> ids = new LinkedHashSet<>();
        for (String key : data.stringPropertyNames()) {
            if (key.startsWith("snippet.") && key.endsWith(".name"))
                ids.add(key.substring(8, key.length() - 5));
        }
        for (String id : ids) {
            String p = "snippet." + id + ".";
            snippets.put(id, new Snippet(id, data.getProperty(p+"name", ""), data.getProperty(p+"command", ""),
                    data.getProperty(p+"language", "Plain Text"), data.getProperty(p+"key", "F6"),
                    data.getProperty(p+"category", "General"), data.getProperty(p+"description", ""),
                    data.getProperty(p+"expansion", ""), Boolean.parseBoolean(data.getProperty(p+"enabled", "true")),
                    Boolean.parseBoolean(data.getProperty(p+"case", "false")),
                    Boolean.parseBoolean(data.getProperty(p+"favorite", "false"))));
        }
    }

    // Imports the simple command.name / command.expansion format from the uploaded 2.x base app.
    private void loadLegacyFormat() {
        Set<String> commands = new LinkedHashSet<>();
        for (String key : data.stringPropertyNames()) {
            if (key.endsWith(".expansion") && !key.startsWith("snippet."))
                commands.add(key.substring(0, key.length() - ".expansion".length()));
        }
        for (String cmd : commands) {
            boolean exists = snippets.values().stream().anyMatch(s -> s.command.equalsIgnoreCase(cmd));
            if (exists) continue;
            String p = cmd + ".";
            String id = UUID.randomUUID().toString();
            snippets.put(id, new Snippet(id, data.getProperty(p+"name", cmd), cmd,
                    data.getProperty(p+"language", "Auto Detect"), data.getProperty("global.key", "F6"),
                    data.getProperty(p+"category", "General"), data.getProperty(p+"description", ""),
                    data.getProperty(p+"expansion", ""), Boolean.parseBoolean(data.getProperty(p+"enabled", "true")),
                    Boolean.parseBoolean(data.getProperty(p+"case", "false")), false));
        }
    }

    private void saveData() {
        Properties out = new Properties();
        out.setProperty("app.version", "3.1");
        out.setProperty("settings.mode", String.valueOf(insertionMode.getSelectedItem()));
        out.setProperty("settings.speed", Integer.toString(typingSpeed.getValue()));
        if (widget != null) {
            out.setProperty("widget.x", Integer.toString(widget.getX()));
            out.setProperty("widget.y", Integer.toString(widget.getY()));
        } else {
            out.setProperty("widget.x", data.getProperty("widget.x", "-1"));
            out.setProperty("widget.y", data.getProperty("widget.y", "-1"));
        }
        int i = 0;
        for (String cat : categories) out.setProperty("category." + i++, cat);
        for (Snippet s : snippets.values()) {
            String p = "snippet." + s.id + ".";
            out.setProperty(p+"name", s.name);
            out.setProperty(p+"command", s.command);
            out.setProperty(p+"language", s.language);
            out.setProperty(p+"key", s.activationKey);
            out.setProperty(p+"category", s.category);
            out.setProperty(p+"description", s.description);
            out.setProperty(p+"expansion", s.expansion);
            out.setProperty(p+"enabled", Boolean.toString(s.enabled));
            out.setProperty(p+"case", Boolean.toString(s.caseSensitive));
            out.setProperty(p+"favorite", Boolean.toString(s.favorite));
        }
        try {
            Files.createDirectories(STORE.getParent());
            Path temp = STORE.resolveSibling("snippets.properties.tmp");
            try (OutputStream stream = Files.newOutputStream(temp)) {
                out.store(stream, "Snippify local snippets");
            }
            try { Files.move(temp, STORE, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
            catch (AtomicMoveNotSupportedException ex) { Files.move(temp, STORE, StandardCopyOption.REPLACE_EXISTING); }
        } catch (IOException ex) {
            message("Could not save snippets: " + ex.getMessage(), "Storage error");
        }
    }

    private void setupKeyboardHook() {
        try {
            robot = new Robot();
            robot.setAutoDelay(12);
            Logger.getLogger("com.github.kwhat.jnativehook").setLevel(Level.OFF);
            GlobalScreen.registerNativeHook();
            GlobalScreen.addNativeKeyListener(this);
            status.setText("RUNNING  •  Type a command, then press its function key");
        } catch (AWTException | NativeHookException ex) {
            status.setText("Listener unavailable: " + ex.getMessage());
            JOptionPane.showMessageDialog(this,
                    "Snippify could not start its global keyboard listener.\n\n" + ex.getMessage(),
                    "Keyboard listener", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void toggleMonitoring() {
        monitoring = !monitoring;
        typed.setLength(0);
        monitorButton.setText(monitoring ? "Pause listener" : "Resume listener");
        status.setText(monitoring ? "RUNNING  •  Type a command, then press its function key" : "Listener paused");
    }

    private boolean snippifyHasFocus() {
        Window active = KeyboardFocusManager.getCurrentKeyboardFocusManager().getActiveWindow();
        if (widget != null && active == widget) return false;
        while (active != null) {
            if (active == this) return true;
            active = active.getOwner();
        }
        return false;
    }

    @Override public synchronized void nativeKeyTyped(NativeKeyEvent e) {
        if (!monitoring || injecting || snippifyHasFocus()) return;
        char ch = e.getKeyChar();
        if (Character.isLetterOrDigit(ch) || ch == '_') {
            typed.append(ch);
            if (typed.length() > 100) typed.delete(0, typed.length() - 100);
        } else if (ch != NativeKeyEvent.CHAR_UNDEFINED) {
            typed.setLength(0);
        }
    }

    @Override public synchronized void nativeKeyPressed(NativeKeyEvent e) {
        int code = e.getKeyCode();

        // Track modifiers from their own press/release events. Global hook
        // modifier masks can be stale or incomplete on some Windows layouts.
        if (code == NativeKeyEvent.VC_CONTROL_L || code == NativeKeyEvent.VC_CONTROL_R) {
            ctrlDown = true;
            return;
        }
        if (code == NativeKeyEvent.VC_ALT_L || code == NativeKeyEvent.VC_ALT_R) {
            altDown = true;
            return;
        }
        if (code == NativeKeyEvent.VC_SHIFT_L || code == NativeKeyEvent.VC_SHIFT_R) {
            shiftDown = true;
            return;
        }

        if (!monitoring || injecting || snippifyHasFocus()) {
            typed.setLength(0);
            return;
        }
        if (code == NativeKeyEvent.VC_BACKSPACE) {
            if (typed.length() > 0) typed.deleteCharAt(typed.length() - 1);
            return;
        }

        String function = functionKeyName(code);
        if (function != null) {
            StringBuilder shortcut = new StringBuilder();
            if (ctrlDown) shortcut.append("Ctrl + ");
            if (altDown) shortcut.append("Alt + ");
            if (shiftDown) shortcut.append("Shift + ");
            shortcut.append(function);

            String candidate = typed.toString();
            typed.setLength(0);
            Snippet match = findMatch(candidate, shortcut.toString());
            if (match != null) SwingUtilities.invokeLater(() -> expand(match));
        } else if (code == NativeKeyEvent.VC_ENTER ||
                code == NativeKeyEvent.VC_ESCAPE ||
                code == NativeKeyEvent.VC_SPACE) {
            typed.setLength(0);
        }
    }

    private String functionKeyName(int code) {
        switch (code) {
            case NativeKeyEvent.VC_F6: return "F6";
            case NativeKeyEvent.VC_F7: return "F7";
            case NativeKeyEvent.VC_F8: return "F8";
            case NativeKeyEvent.VC_F9: return "F9";
            case NativeKeyEvent.VC_F10: return "F10";
            case NativeKeyEvent.VC_F11: return "F11";
            case NativeKeyEvent.VC_F12: return "F12";
            default: return null;
        }
    }

    private synchronized Snippet findMatch(String candidate, String key) {
        if (candidate.isEmpty()) return null;
        for (Snippet s : snippets.values()) {
            if (!s.enabled || !s.activationKey.equals(key)) continue;
            boolean same = s.caseSensitive ? candidate.equals(s.command) : candidate.equalsIgnoreCase(s.command);
            if (same) return s;
        }
        return null;
    }

    private void expand(Snippet s) {
        if (robot == null || !monitoring) return;
        injecting = true;
        try {
            for (int i = 0; i < s.command.length(); i++) {
                robot.keyPress(KeyEvent.VK_BACK_SPACE);
                robot.keyRelease(KeyEvent.VK_BACK_SPACE);
            }
            String normalized = s.expansion.replace("\r\n", "\n").replace("\r", "\n");
            if ("Simulated typing".equals(insertionMode.getSelectedItem())) {
                typeExpansion(normalized);
            } else {
                pasteText(normalized);
            }
            SwingUtilities.invokeLater(() -> status.setText("Expanded: " + s.command + "  •  " + s.name));
        } catch (Exception ex) {
            SwingUtilities.invokeLater(() -> status.setText("Expansion failed: " + ex.getMessage()));
        } finally {
            robot.delay(120);
            injecting = false;
        }
    }

    private void pasteText(String text) {
        String windowsText = text.replace("\n", "\r\n");
        Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(windowsText), null);
        robot.keyPress(KeyEvent.VK_CONTROL);
        robot.keyPress(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_V);
        robot.keyRelease(KeyEvent.VK_CONTROL);
    }

    private void typeExpansion(String text) {
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (!typeCharacter(ch)) {
                // Preserve uncommon and Unicode characters by pasting the remaining tail.
                pasteText(text.substring(i));
                return;
            }
            robot.delay(typingSpeed.getValue());
        }
    }

    private boolean typeCharacter(char ch) {
        if (ch == '\r') return true;
        if (ch == '\n') return pressKey(KeyEvent.VK_ENTER, false);
        if (ch == '\t') return pressKey(KeyEvent.VK_TAB, false);
        if (ch == ' ') return pressKey(KeyEvent.VK_SPACE, false);

        boolean shift = false;
        int code = 0;
        if (Character.isLetter(ch) && ch <= 127) {
            char lower = Character.toLowerCase(ch);
            code = KeyEvent.VK_A + (lower - 'a');
            shift = Character.isUpperCase(ch);
        } else if (Character.isDigit(ch)) {
            code = KeyEvent.VK_0 + (ch - '0');
        } else {
            String shiftedDigits = ")!@#$%^&*(";
            int digitIndex = shiftedDigits.indexOf(ch);
            if (digitIndex >= 0) {
                code = KeyEvent.VK_0 + digitIndex;
                shift = true;
            } else {
                switch (ch) {
                    case '-': code = KeyEvent.VK_MINUS; break;
                    case '_': code = KeyEvent.VK_MINUS; shift = true; break;
                    case '=': code = KeyEvent.VK_EQUALS; break;
                    case '+': code = KeyEvent.VK_EQUALS; shift = true; break;
                    case '[': code = KeyEvent.VK_OPEN_BRACKET; break;
                    case '{': code = KeyEvent.VK_OPEN_BRACKET; shift = true; break;
                    case ']': code = KeyEvent.VK_CLOSE_BRACKET; break;
                    case '}': code = KeyEvent.VK_CLOSE_BRACKET; shift = true; break;
                    case 92: code = KeyEvent.VK_BACK_SLASH; break;
                    case '|': code = KeyEvent.VK_BACK_SLASH; shift = true; break;
                    case ';': code = KeyEvent.VK_SEMICOLON; break;
                    case ':': code = KeyEvent.VK_SEMICOLON; shift = true; break;
                    case 39: code = KeyEvent.VK_QUOTE; break;
                    case 34: code = KeyEvent.VK_QUOTE; shift = true; break;
                    case ',': code = KeyEvent.VK_COMMA; break;
                    case '<': code = KeyEvent.VK_COMMA; shift = true; break;
                    case '.': code = KeyEvent.VK_PERIOD; break;
                    case '>': code = KeyEvent.VK_PERIOD; shift = true; break;
                    case '/': code = KeyEvent.VK_SLASH; break;
                    case '?': code = KeyEvent.VK_SLASH; shift = true; break;
                    case 96: code = KeyEvent.VK_BACK_QUOTE; break;
                    case '~': code = KeyEvent.VK_BACK_QUOTE; shift = true; break;
                    default: return false;
                }
            }
        }
        return pressKey(code, shift);
    }

    private boolean pressKey(int code, boolean shift) {
        if (code == 0) return false;
        if (shift) robot.keyPress(KeyEvent.VK_SHIFT);
        robot.keyPress(code);
        robot.keyRelease(code);
        if (shift) robot.keyRelease(KeyEvent.VK_SHIFT);
        return true;
    }

    private int parseInt(String value, int fallback) {
        try { return Integer.parseInt(value); }
        catch (Exception ignored) { return fallback; }
    }

    @Override public synchronized void nativeKeyReleased(NativeKeyEvent e) {
        int code = e.getKeyCode();
        if (code == NativeKeyEvent.VC_CONTROL_L || code == NativeKeyEvent.VC_CONTROL_R) ctrlDown = false;
        if (code == NativeKeyEvent.VC_ALT_L || code == NativeKeyEvent.VC_ALT_R) altDown = false;
        if (code == NativeKeyEvent.VC_SHIFT_L || code == NativeKeyEvent.VC_SHIFT_R) shiftDown = false;
    }

    private void minimiseToWidget() {
        if (widgetMode) return;
        previousBounds = getBounds();
        widgetMode = true;

        // An ownerless window is intentional: hiding the JFrame must not
        // automatically hide its owned windows on Windows/AWT.
        widget = new JWindow();
        widget.setAlwaysOnTop(true);
        widget.setSize(60, 60);
        widget.setBackground(new Color(0, 0, 0, 0));

        JComponent mark = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(8, 26, 44));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 20, 20);
                g2.setColor(CYAN);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 20, 20);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 34));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("S", (getWidth() - fm.stringWidth("S")) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        mark.setToolTipText("Drag to move • Double-click to restore");
        mark.setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
        widget.setContentPane(mark);

        int savedX = parseInt(data.getProperty("widget.x"), -1);
        int savedY = parseInt(data.getProperty("widget.y"), -1);
        if (savedX >= 0 && savedY >= 0) widget.setLocation(savedX, savedY);
        else widget.setLocation(previousBounds.x + previousBounds.width - 76, previousBounds.y + 35);

        final Point[] pressOffset = {null};
        final boolean[] dragged = {false};
        mark.addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (e.getClickCount() >= 2) {
                    restoreFromWidget();
                    return;
                }
                pressOffset[0] = e.getPoint();
                dragged[0] = false;
            }

            @Override public void mouseReleased(MouseEvent e) {
                if (widget != null) {
                    data.setProperty("widget.x", Integer.toString(widget.getX()));
                    data.setProperty("widget.y", Integer.toString(widget.getY()));
                    saveData();
                }
                pressOffset[0] = null;
            }
        });
        mark.addMouseMotionListener(new MouseMotionAdapter() {
            @Override public void mouseDragged(MouseEvent e) {
                if (pressOffset[0] == null || widget == null) return;
                dragged[0] = true;
                widget.setLocation(e.getXOnScreen() - pressOffset[0].x,
                        e.getYOnScreen() - pressOffset[0].y);
            }
        });

        widget.setVisible(true);
        setVisible(false);
    }

    private void restoreFromWidget() {
        if (!widgetMode) return;
        if (widget != null) { widget.dispose(); widget = null; }
        widgetMode = false;
        if (previousBounds != null) setBounds(previousBounds);
        setVisible(true);
        setState(JFrame.NORMAL);
        toFront();
        requestFocus();
    }

    private void shutdown() {
        saveData();
        try { if (GlobalScreen.isNativeHookRegistered()) GlobalScreen.unregisterNativeHook(); }
        catch (NativeHookException ignored) { }
        dispose();
        System.exit(0);
    }

    private void message(String text, String title) {
        JOptionPane.showMessageDialog(this, text, title, JOptionPane.INFORMATION_MESSAGE);
    }

    private static BufferedImage createLogoImage() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        BrandLogo logo = new BrandLogo(64);
        logo.setSize(64, 64);
        logo.paint(g);
        g.dispose();
        return image;
    }

    private static final class BrandLogo extends JComponent {
        private final int size;
        BrandLogo(int size) {
            this.size = size;
            setPreferredSize(new Dimension(size, size));
            setMinimumSize(new Dimension(size, size));
            setOpaque(false);
        }
        @Override protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g.setPaint(new GradientPaint(0, 0, new Color(25, 77, 112), w, h, new Color(10, 24, 48)));
            g.fillRoundRect(1, 1, w - 2, h - 2, 15, 15);
            g.setColor(new Color(42, 220, 232, 190));
            g.setStroke(new BasicStroke(Math.max(1.5f, w / 25f)));
            g.drawRoundRect(2, 2, w - 5, h - 5, 14, 14);
            // Stylised code brackets surrounding a glowing S.
            g.setFont(new Font("Segoe UI", Font.BOLD, Math.max(15, w / 2)));
            g.setColor(new Color(93, 244, 247));
            FontMetrics fm = g.getFontMetrics();
            String mark = "S";
            g.drawString(mark, (w - fm.stringWidth(mark)) / 2, (h + fm.getAscent() - fm.getDescent()) / 2 + 1);
            g.setStroke(new BasicStroke(Math.max(1.5f, w / 28f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            int pad = Math.max(7, w / 7);
            g.drawLine(pad, h / 3, pad - 3, h / 2);
            g.drawLine(pad - 3, h / 2, pad, h * 2 / 3);
            g.drawLine(w - pad, h / 3, w - pad + 3, h / 2);
            g.drawLine(w - pad + 3, h / 2, w - pad, h * 2 / 3);
            g.dispose();
        }
    }

    private static final class RoundedPanel extends JPanel {
        private final Color color;
        private final int radius;
        RoundedPanel(Color color, int radius) { this.color=color; this.radius=radius; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color); g2.fillRoundRect(0,0,getWidth(),getHeight(),radius,radius);
            g2.setColor(BORDER); g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0,0,getWidth()-1,getHeight()-1,radius,radius);
            g2.dispose(); super.paintComponent(g);
        }
    }

    private static final class SnippetRenderer extends JPanel implements ListCellRenderer<Snippet> {
        private final JLabel title = new JLabel();
        private final JLabel detail = new JLabel();
        SnippetRenderer() {
            setOpaque(false); setLayout(new BorderLayout(3,4));
            setBorder(new EmptyBorder(9,10,8,8));
            title.setFont(new Font("Segoe UI", Font.BOLD, 12));
            detail.setFont(new Font("Consolas", Font.PLAIN, 10));
            add(title, BorderLayout.NORTH); add(detail, BorderLayout.CENTER);
        }
        @Override public Component getListCellRendererComponent(JList<? extends Snippet> list, Snippet s,
                int index, boolean selected, boolean focus) {
            title.setText((s.favorite ? "★  " : "") + s.name + (s.enabled ? "" : "  · paused"));
            detail.setText(s.command + "   •   " + s.category + "   •   " + s.activationKey);
            title.setForeground(selected ? CYAN : TEXT);
            detail.setForeground(MUTED);
            setBackground(selected ? new Color(29,48,70) : PANEL);
            setOpaque(true);
            return this;
        }
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); }
        catch (Exception ignored) { }
        UIManager.put("ComboBox.background", PANEL_2);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", new Color(25, 91, 112));
        UIManager.put("ComboBox.selectionForeground", Color.WHITE);
        UIManager.put("List.background", PANEL_2);
        UIManager.put("List.foreground", TEXT);
        SwingUtilities.invokeLater(() -> new Main().setVisible(true));
    }
}
