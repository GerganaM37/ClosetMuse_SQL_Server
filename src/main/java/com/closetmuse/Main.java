package com.closetmuse;

import com.closetmuse.database.DatabaseConnection;
import com.closetmuse.dao.ClothingDAO;
import com.closetmuse.model.ClothingItem;
import com.closetmuse.util.ImagePathResolver;
import com.closetmuse.service.BackgroundRemovalService;
import com.closetmuse.ui.OutfitEditorPanel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableRowSorter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.imageio.ImageIO;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

public class Main {

    private static final Color DARK = new Color(31, 30, 28);
    private static final Color GOLD = new Color(190, 155, 95);
    private static final Color IVORY = new Color(248, 246, 241);
    private static final Color WHITE = Color.WHITE;
    private static final Color TEXT = new Color(55, 53, 49);
    private static final Color MUTED = new Color(135, 130, 120);
    private static final Color HEART = new Color(176, 75, 85);

    private final ClothingDAO clothingDAO = new ClothingDAO();

    private JFrame frame;
    private CardLayout contentLayout;
    private JPanel mainContentHost;

    private JTable clothingTable;
    private JTable favoritesTable;

    private DefaultTableModel tableModel;
    private DefaultTableModel favoritesTableModel;

    private JTextField searchField;

    private JComboBox<String> categoryFilter;
    private JComboBox<String> colorFilter;
    private JComboBox<String> brandFilter;

    private JLabel totalItemsLabel;
    private JLabel totalValueLabel;
    private JLabel categoryLabel;

    private boolean updatingFilters = false;

    // Превключване между табличен и галериен изглед.
    private CardLayout wardrobeViewLayout;
    private JPanel wardrobeViewHost;
    private JPanel galleryPanel;

    public static void main(String[] args) {
        DatabaseConnection.initializeDatabase();

        SwingUtilities.invokeLater(() -> new Main().createWindow());
    }

    // =========================================================
    // ОСНОВЕН ПРОЗОРЕЦ
    // =========================================================

    private void createWindow() {

        frame = new JFrame("ClosetMuse | Дигитален гардероб");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1450, 850);
        frame.setMinimumSize(new Dimension(1100, 700));
        frame.setLocationRelativeTo(null);
        frame.setLayout(new BorderLayout());
        frame.getContentPane().setBackground(IVORY);

        contentLayout = new CardLayout();
        mainContentHost = new JPanel(contentLayout);

        mainContentHost.add(createMainContent(), "wardrobe");
        mainContentHost.add(new OutfitEditorPanel(), "outfits");
        mainContentHost.add(createFavoritesContent(), "favorites");

        frame.add(createSidebar(), BorderLayout.WEST);
        frame.add(mainContentHost, BorderLayout.CENTER);

        refreshTable();

        frame.setVisible(true);
    }

    // =========================================================
    // ЛЯВО МЕНЮ
    // =========================================================

    private JPanel createSidebar() {

        JPanel sidebar = new JPanel();
        sidebar.setBackground(DARK);
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(35, 22, 25, 22));

        JLabel brand = new JLabel("CLOSETMUSE");
        brand.setFont(new Font("Serif", Font.BOLD, 25));
        brand.setForeground(GOLD);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("THE DIGITAL WARDROBE");
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 9));
        subtitle.setForeground(new Color(190, 185, 175));
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(7));
        sidebar.add(subtitle);
        sidebar.add(Box.createVerticalStrut(65));

        JLabel menuTitle = new JLabel("МОЯТА КОЛЕКЦИЯ");
        menuTitle.setFont(new Font("SansSerif", Font.BOLD, 10));
        menuTitle.setForeground(MUTED);
        menuTitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(menuTitle);
        sidebar.add(Box.createVerticalStrut(18));

        sidebar.add(createMenuButton("✦   Моят гардероб", "wardrobe"));
        sidebar.add(Box.createVerticalStrut(9));
        sidebar.add(createMenuButton("◇   Тоалети", "outfits"));
        sidebar.add(Box.createVerticalStrut(9));
        sidebar.add(createMenuButton("♥   Любими", "favorites"));

        sidebar.add(Box.createVerticalGlue());

        JLabel footer = new JLabel("СТИЛЪТ Е ЛИЧЕН.");
        footer.setFont(new Font("SansSerif", Font.PLAIN, 9));
        footer.setForeground(MUTED);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);

        sidebar.add(footer);

        return sidebar;
    }

    private JButton createMenuButton(String title, String page) {

        JButton button = new JButton(title);

        button.setFont(new Font("SansSerif", Font.PLAIN, 14));
        button.setForeground(new Color(220, 216, 207));
        button.setBackground(DARK);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setBorder(new EmptyBorder(14, 12, 14, 12));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setOpaque(true);
        button.setBorderPainted(false);

        button.addActionListener(e -> {

            contentLayout.show(mainContentHost, page);

            if ("favorites".equals(page)) {
                refreshFavoritesTable();
            }
        });

        return button;
    }

    // =========================================================
    // ОСНОВНА СТРАНИЦА - ГАРДЕРОБ
    // =========================================================

    private JPanel createMainContent() {

        JPanel content = new JPanel(new BorderLayout(0, 25));
        content.setBackground(IVORY);
        content.setBorder(new EmptyBorder(35, 38, 30, 38));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));

        JLabel greeting = new JLabel("ТВОЯТА ЛИЧНА КОЛЕКЦИЯ");
        greeting.setFont(new Font("SansSerif", Font.BOLD, 10));
        greeting.setForeground(GOLD);

        JLabel title = new JLabel("Моят гардероб");
        title.setFont(new Font("Serif", Font.PLAIN, 36));
        title.setForeground(TEXT);

        JLabel description = new JLabel(
            "Едно специално място за всичко, което обичаш да носиш."
        );

        description.setFont(new Font("SansSerif", Font.PLAIN, 13));
        description.setForeground(MUTED);

        heading.add(greeting);
        heading.add(Box.createVerticalStrut(8));
        heading.add(title);
        heading.add(Box.createVerticalStrut(7));
        heading.add(description);

        JButton addButton = new JButton("+  Добави дреха");
        stylePrimaryButton(addButton);
        addButton.addActionListener(e -> showItemDialog(null));

        header.add(heading, BorderLayout.WEST);
        header.add(addButton, BorderLayout.EAST);

        JPanel center = new JPanel(new BorderLayout(0, 22));
        center.setOpaque(false);

        center.add(createStatistics(), BorderLayout.NORTH);
        center.add(createWardrobePanel(), BorderLayout.CENTER);

        content.add(header, BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);

        return content;
    }

    // =========================================================
    // СТАТИСТИКА
    // =========================================================

    private JPanel createStatistics() {

        JPanel statistics = new JPanel(new GridLayout(1, 3, 16, 0));
        statistics.setOpaque(false);

        totalItemsLabel = new JLabel("0");
        totalValueLabel = new JLabel("0,00 €");
        categoryLabel = new JLabel("0");

        statistics.add(createStatCard(
            "ОБЩО ДРЕХИ",
            totalItemsLabel,
            "Брой дрехи в гардероба"
        ));

        statistics.add(createStatCard(
            "СТОЙНОСТ НА ГАРДЕРОБА",
            totalValueLabel,
            "Обща стойност в евро"
        ));

        statistics.add(createStatCard(
            "КАТЕГОРИИ",
            categoryLabel,
            "Различни видове дрехи"
        ));

        return statistics;
    }

    private JPanel createStatCard(
        String heading,
        JLabel value,
        String note
    ) {

        JPanel card = new JPanel();
        card.setBackground(WHITE);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));

        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(232, 228, 219)),
            new EmptyBorder(18, 20, 18, 20)
        ));

        JLabel title = new JLabel(heading);
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        title.setForeground(MUTED);

        value.setFont(new Font("Serif", Font.BOLD, 27));
        value.setForeground(TEXT);

        JLabel description = new JLabel(note);
        description.setFont(new Font("SansSerif", Font.PLAIN, 11));
        description.setForeground(MUTED);

        card.add(title);
        card.add(Box.createVerticalStrut(10));
        card.add(value);
        card.add(Box.createVerticalStrut(5));
        card.add(description);

        return card;
    }

    // =========================================================
    // ГАРДЕРОБ - ТАБЛИЦА И ГАЛЕРИЯ
    // =========================================================

    private JPanel createWardrobePanel() {

        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(WHITE);
        panel.setBorder(new EmptyBorder(22, 22, 18, 22));

        // Заглавие, търсачка и бутони за изглед.
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);

        JLabel title = new JLabel("Всички дрехи");
        title.setFont(new Font("Serif", Font.BOLD, 22));
        title.setForeground(TEXT);

        searchField = new JTextField();
        searchField.setPreferredSize(new Dimension(230, 36));
        searchField.setFont(new Font("SansSerif", Font.PLAIN, 12));

        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(225, 220, 210)),
            new EmptyBorder(5, 10, 5, 10)
        ));

        searchField.setToolTipText(
            "Търсене по име, марка или категория"
        );

        JButton tableViewButton = new JButton("Таблица");
        JButton galleryViewButton = new JButton("Галерия");

        styleSecondaryButton(tableViewButton);
        styleSecondaryButton(galleryViewButton);

        ButtonGroup viewGroup = new ButtonGroup();
        viewGroup.add(tableViewButton);
        viewGroup.add(galleryViewButton);

        tableViewButton.setSelected(true);

        tableViewButton.addActionListener(e ->
            wardrobeViewLayout.show(wardrobeViewHost, "table")
        );

        galleryViewButton.addActionListener(e -> {
            refreshGallery();
            wardrobeViewLayout.show(wardrobeViewHost, "gallery");
        });

        JPanel searchAndView = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        searchAndView.setOpaque(false);
        searchAndView.add(searchField);
        searchAndView.add(tableViewButton);
        searchAndView.add(galleryViewButton);

        searchField.getDocument().addDocumentListener(
            new DocumentListener() {

                public void insertUpdate(DocumentEvent e) {
                    filterTable();
                }

                public void removeUpdate(DocumentEvent e) {
                    filterTable();
                }

                public void changedUpdate(DocumentEvent e) {
                    filterTable();
                }
            }
        );

        top.add(title, BorderLayout.WEST);
        top.add(searchAndView, BorderLayout.EAST);

        // Падащи менюта за филтриране.
        JPanel filterPanel = createFilterPanel();

        JPanel topContainer = new JPanel();
        topContainer.setOpaque(false);
        topContainer.setLayout(new BoxLayout(topContainer, BoxLayout.Y_AXIS));

        topContainer.add(top);
        topContainer.add(Box.createVerticalStrut(16));
        topContainer.add(filterPanel);

        // Създаваме таблицата.
        tableModel = createClothingTableModel();
        clothingTable = createStyledTable(tableModel);

        JScrollPane scrollPane = new JScrollPane(clothingTable);
        scrollPane.setBorder(
            BorderFactory.createLineBorder(new Color(239, 236, 230))
        );
        scrollPane.getViewport().setBackground(WHITE);

        // Създаваме галерията.
        wardrobeViewLayout = new CardLayout();
        wardrobeViewHost = new JPanel(wardrobeViewLayout);
        wardrobeViewHost.setBackground(WHITE);

        wardrobeViewHost.add(scrollPane, "table");

        galleryPanel = new JPanel(new GridLayout(0, 3, 18, 18));
        galleryPanel.setBackground(WHITE);
        galleryPanel.setBorder(new EmptyBorder(8, 8, 8, 8));

        JScrollPane galleryScrollPane = new JScrollPane(galleryPanel);
        galleryScrollPane.setBorder(
            BorderFactory.createLineBorder(new Color(239, 236, 230))
        );
        galleryScrollPane.getViewport().setBackground(WHITE);
        galleryScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        wardrobeViewHost.add(galleryScrollPane, "gallery");
        wardrobeViewLayout.show(wardrobeViewHost, "table");

        // Бутони за действия.
        JButton editButton = new JButton("Редактирай");
        styleSecondaryButton(editButton);
        editButton.addActionListener(e -> editSelectedItem());

        JButton deleteButton = new JButton("Изтрий избраната");
        styleSecondaryButton(deleteButton);
        deleteButton.addActionListener(e -> deleteSelectedItem());

        JButton refreshButton = new JButton("Обнови");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> refreshTable());

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 9, 0)
        );

        actions.setOpaque(false);
        actions.add(refreshButton);
        actions.add(editButton);
        actions.add(deleteButton);

        panel.add(topContainer, BorderLayout.NORTH);
        panel.add(wardrobeViewHost, BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    // =========================================================
    // ПАНЕЛ С ФИЛТРИТЕ
    // =========================================================

    private JPanel createFilterPanel() {

        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        panel.setOpaque(false);

        categoryFilter = createFilterComboBox("Всички категории");
        colorFilter = createFilterComboBox("Всички цветове");
        brandFilter = createFilterComboBox("Всички марки");

        categoryFilter.addActionListener(e -> {
            if (!updatingFilters) {
                filterTable();
            }
        });

        colorFilter.addActionListener(e -> {
            if (!updatingFilters) {
                filterTable();
            }
        });

        brandFilter.addActionListener(e -> {
            if (!updatingFilters) {
                filterTable();
            }
        });

        panel.add(createFilterField("КАТЕГОРИЯ", categoryFilter));
        panel.add(createFilterField("ЦВЯТ", colorFilter));
        panel.add(createFilterField("МАРКА", brandFilter));

        JButton clearButton = new JButton("Изчисти филтрите");
        styleSecondaryButton(clearButton);

        clearButton.addActionListener(e -> clearFilters());

        panel.add(clearButton);

        return panel;
    }

    private JComboBox<String> createFilterComboBox(String firstOption) {

        JComboBox<String> comboBox = new JComboBox<>();
        comboBox.addItem(firstOption);

        comboBox.setFont(new Font("SansSerif", Font.PLAIN, 11));
        comboBox.setForeground(TEXT);
        comboBox.setBackground(WHITE);
        comboBox.setPreferredSize(new Dimension(155, 34));
        comboBox.setFocusable(false);

        return comboBox;
    }

    private JPanel createFilterField(
        String title,
        JComboBox<String> comboBox
    ) {

        JPanel field = new JPanel();
        field.setOpaque(false);
        field.setLayout(new BoxLayout(field, BoxLayout.Y_AXIS));

        JLabel label = new JLabel(title);
        label.setFont(new Font("SansSerif", Font.BOLD, 9));
        label.setForeground(MUTED);

        field.add(label);
        field.add(Box.createVerticalStrut(5));
        field.add(comboBox);

        return field;
    }

    // =========================================================
    // АВТОМАТИЧНО ЗАРЕЖДАНЕ НА ОПЦИИТЕ ЗА ФИЛТРИРАНЕ
    // =========================================================

    private void updateFilterOptions(List<ClothingItem> items) {

        if (categoryFilter == null
                || colorFilter == null
                || brandFilter == null) {
            return;
        }

        String selectedCategory =
            (String) categoryFilter.getSelectedItem();

        String selectedColor =
            (String) colorFilter.getSelectedItem();

        String selectedBrand =
            (String) brandFilter.getSelectedItem();

        Set<String> categories = new TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );

        Set<String> colors = new TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );

        Set<String> brands = new TreeSet<>(
            String.CASE_INSENSITIVE_ORDER
        );

        for (ClothingItem item : items) {

            if (item.getCategory() != null
                    && !item.getCategory().isBlank()) {
                categories.add(item.getCategory().trim());
            }

            if (item.getColor() != null
                    && !item.getColor().isBlank()) {
                colors.add(item.getColor().trim());
            }

            if (item.getBrand() != null
                    && !item.getBrand().isBlank()) {
                brands.add(item.getBrand().trim());
            }
        }

        updatingFilters = true;

        updateComboBox(
            categoryFilter,
            "Всички категории",
            categories,
            selectedCategory
        );

        updateComboBox(
            colorFilter,
            "Всички цветове",
            colors,
            selectedColor
        );

        updateComboBox(
            brandFilter,
            "Всички марки",
            brands,
            selectedBrand
        );

        updatingFilters = false;
    }

    private void updateComboBox(
        JComboBox<String> comboBox,
        String defaultOption,
        Set<String> values,
        String previousSelection
    ) {

        comboBox.removeAllItems();
        comboBox.addItem(defaultOption);

        for (String value : values) {
            comboBox.addItem(value);
        }

        if (previousSelection != null) {

            for (int i = 0; i < comboBox.getItemCount(); i++) {

                if (comboBox.getItemAt(i).equalsIgnoreCase(
                        previousSelection)) {

                    comboBox.setSelectedIndex(i);
                    return;
                }
            }
        }

        comboBox.setSelectedIndex(0);
    }

    // =========================================================
    // ПРИЛАГАНЕ НА ВСИЧКИ ФИЛТРИ ЕДНОВРЕМЕННО
    // =========================================================

    private void filterTable() {

        if (tableModel == null || clothingTable == null) {
            return;
        }

        String search = searchField.getText().trim();

        String selectedCategory =
            categoryFilter == null
                ? null
                : (String) categoryFilter.getSelectedItem();

        String selectedColor =
            colorFilter == null
                ? null
                : (String) colorFilter.getSelectedItem();

        String selectedBrand =
            brandFilter == null
                ? null
                : (String) brandFilter.getSelectedItem();

        TableRowSorter<DefaultTableModel> sorter =
            new TableRowSorter<>(tableModel);

        clothingTable.setRowSorter(sorter);

        sorter.setRowFilter(new RowFilter<DefaultTableModel, Integer>() {

            @Override
            public boolean include(
                Entry<? extends DefaultTableModel,
                ? extends Integer> entry
            ) {

                String name = safe(
                    String.valueOf(entry.getValue(4))
                );

                String category = safe(
                    String.valueOf(entry.getValue(5))
                );

                String brand = safe(
                    String.valueOf(entry.getValue(6))
                );

                String color = safe(
                    String.valueOf(entry.getValue(8))
                );

                // Текстово търсене.
                if (!search.isEmpty()) {

                    String searchable =
                        name + " " + category + " " + brand;

                    if (!searchable.toLowerCase().contains(
                            search.toLowerCase())) {
                        return false;
                    }
                }

                // Филтър по категория.
                if (selectedCategory != null
                        && !"Всички категории".equals(selectedCategory)) {

                    if (!category.equalsIgnoreCase(selectedCategory)) {
                        return false;
                    }
                }

                // Филтър по цвят.
                if (selectedColor != null
                        && !"Всички цветове".equals(selectedColor)) {

                    if (!color.equalsIgnoreCase(selectedColor)) {
                        return false;
                    }
                }

                // Филтър по марка.
                if (selectedBrand != null
                        && !"Всички марки".equals(selectedBrand)) {

                    if (!brand.equalsIgnoreCase(selectedBrand)) {
                        return false;
                    }
                }

                return true;
            }
        });

        // Поддържаме същите филтри и в галерийния изглед.
        refreshGallery();
    }

    // =========================================================
    // ИЗЧИСТВАНЕ НА ФИЛТРИТЕ
    // =========================================================

    private void clearFilters() {

        updatingFilters = true;

        if (categoryFilter != null) {
            categoryFilter.setSelectedIndex(0);
        }

        if (colorFilter != null) {
            colorFilter.setSelectedIndex(0);
        }

        if (brandFilter != null) {
            brandFilter.setSelectedIndex(0);
        }

        if (searchField != null) {
            searchField.setText("");
        }

        updatingFilters = false;

        filterTable();
    }

    // =========================================================
    // ГАЛЕРИЕН ИЗГЛЕД НА ГАРДЕРОБА
    // =========================================================

    private void refreshGallery() {

        if (galleryPanel == null) {
            return;
        }

        galleryPanel.removeAll();

        List<ClothingItem> items = clothingDAO.getAllItems();
        int shown = 0;

        for (ClothingItem item : items) {

            if (matchesCurrentFilters(item)) {
                galleryPanel.add(createGalleryCard(item));
                shown++;
            }
        }

        if (shown == 0) {

            JPanel emptyPanel = new JPanel(new GridBagLayout());
            emptyPanel.setBackground(WHITE);

            JLabel emptyLabel = new JLabel(
                "Няма дрехи, които отговарят на избраните филтри."
            );

            emptyLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
            emptyLabel.setForeground(MUTED);

            emptyPanel.add(emptyLabel);

            galleryPanel.setLayout(new BorderLayout());
            galleryPanel.add(emptyPanel, BorderLayout.CENTER);

        } else {

            galleryPanel.setLayout(new GridLayout(0, 3, 18, 18));
        }

        galleryPanel.revalidate();
        galleryPanel.repaint();
    }

    private boolean matchesCurrentFilters(ClothingItem item) {

        String search = searchField == null
            ? ""
            : searchField.getText().trim().toLowerCase();

        String selectedCategory = categoryFilter == null
            ? null
            : (String) categoryFilter.getSelectedItem();

        String selectedColor = colorFilter == null
            ? null
            : (String) colorFilter.getSelectedItem();

        String selectedBrand = brandFilter == null
            ? null
            : (String) brandFilter.getSelectedItem();

        String name = safe(item.getName()).toLowerCase();
        String category = safe(item.getCategory()).toLowerCase();
        String brand = safe(item.getBrand()).toLowerCase();
        String color = safe(item.getColor()).toLowerCase();

        if (!search.isEmpty()
                && !(name + " " + category + " " + brand).contains(search)) {
            return false;
        }

        if (selectedCategory != null
                && !"Всички категории".equals(selectedCategory)
                && !category.equals(selectedCategory.toLowerCase())) {
            return false;
        }

        if (selectedColor != null
                && !"Всички цветове".equals(selectedColor)
                && !color.equals(selectedColor.toLowerCase())) {
            return false;
        }

        if (selectedBrand != null
                && !"Всички марки".equals(selectedBrand)
                && !brand.equals(selectedBrand.toLowerCase())) {
            return false;
        }

        return true;
    }

    private JPanel createGalleryCard(ClothingItem item) {

        JPanel card = new JPanel(new BorderLayout(0, 10));
        card.setBackground(WHITE);

        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(232, 228, 219)),
            new EmptyBorder(12, 12, 12, 12)
        ));

        card.setPreferredSize(new Dimension(220, 330));

        JLabel imageLabel = new JLabel(
            createGalleryImage(item.getImagePath()),
            SwingConstants.CENTER
        );

        imageLabel.setOpaque(true);
        imageLabel.setBackground(new Color(249, 248, 245));
        imageLabel.setPreferredSize(new Dimension(190, 205));
        imageLabel.setCursor(new Cursor(Cursor.HAND_CURSOR));
        imageLabel.setToolTipText("Натисни за голям преглед");

        if (imageLabel.getIcon() == null) {
            imageLabel.setText("Няма снимка");
            imageLabel.setForeground(MUTED);
            imageLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        }

        imageLabel.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {
                openImageViewer(item);
            }
        });

        JPanel details = new JPanel();
        details.setOpaque(false);
        details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));

        JLabel nameLabel = new JLabel(safe(item.getName()));
        nameLabel.setFont(new Font("Serif", Font.BOLD, 17));
        nameLabel.setForeground(TEXT);
        nameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        String brandAndCategory = safe(item.getBrand());

        if (!safe(item.getCategory()).isBlank()) {

            if (!brandAndCategory.isBlank()) {
                brandAndCategory += "  •  ";
            }

            brandAndCategory += safe(item.getCategory());
        }

        JLabel detailsLabel = new JLabel(
            brandAndCategory.isBlank() ? " " : brandAndCategory
        );

        detailsLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        detailsLabel.setForeground(MUTED);
        detailsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel priceLabel = new JLabel(
            String.format("%.2f €", item.getPrice())
        );

        priceLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        priceLabel.setForeground(GOLD);
        priceLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        details.add(nameLabel);
        details.add(Box.createVerticalStrut(4));
        details.add(detailsLabel);
        details.add(Box.createVerticalStrut(8));
        details.add(priceLabel);

        JButton favoriteButton = new JButton(
            item.isFavorite() ? "♥ Любими" : "♡ Добави в любими"
        );

        favoriteButton.setFont(new Font("SansSerif", Font.PLAIN, 11));
        favoriteButton.setForeground(
            item.isFavorite() ? HEART : TEXT
        );

        favoriteButton.setBackground(IVORY);
        favoriteButton.setOpaque(true);
        favoriteButton.setBorder(
            BorderFactory.createLineBorder(new Color(232, 228, 219))
        );

        favoriteButton.setFocusPainted(false);
        favoriteButton.setCursor(new Cursor(Cursor.HAND_CURSOR));

        favoriteButton.addActionListener(e ->
            toggleFavorite(item.getId())
        );

        JButton editButton = new JButton("Редактирай");
        styleSecondaryButton(editButton);
        editButton.addActionListener(e -> showItemDialog(item));

        JPanel cardActions = new JPanel(new BorderLayout(7, 0));
        cardActions.setOpaque(false);
        cardActions.add(favoriteButton, BorderLayout.CENTER);
        cardActions.add(editButton, BorderLayout.EAST);

        JPanel lower = new JPanel(new BorderLayout(0, 10));
        lower.setOpaque(false);
        lower.add(details, BorderLayout.CENTER);
        lower.add(cardActions, BorderLayout.SOUTH);

        card.add(imageLabel, BorderLayout.CENTER);
        card.add(lower, BorderLayout.SOUTH);

        return card;
    }

    private ImageIcon createGalleryImage(String imagePath) {

        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }

        try {

            File imageFile = ImagePathResolver.resolve(imagePath);

            if (!imageFile.exists()) {
                return null;
            }

            BufferedImage original = ImageIO.read(imageFile);

            if (original == null) {
                return null;
            }

            int maxWidth = 190;
            int maxHeight = 205;

            double scale = Math.min(
                (double) maxWidth / original.getWidth(),
                (double) maxHeight / original.getHeight()
            );

            int width = Math.max(
                1,
                (int) (original.getWidth() * scale)
            );

            int height = Math.max(
                1,
                (int) (original.getHeight() * scale)
            );

            Image scaled = original.getScaledInstance(
                width,
                height,
                Image.SCALE_SMOOTH
            );

            return new ImageIcon(scaled);

        } catch (IOException e) {

            System.err.println(
                "Грешка при зареждане на снимка в галерията: "
                    + e.getMessage()
            );

            return null;
        }
    }

    // =========================================================
    // СЕКЦИЯ ЛЮБИМИ
    // =========================================================

    private JPanel createFavoritesContent() {

        JPanel content = new JPanel(new BorderLayout(0, 25));
        content.setBackground(IVORY);
        content.setBorder(new EmptyBorder(35, 38, 30, 38));

        JPanel heading = new JPanel();
        heading.setOpaque(false);
        heading.setLayout(new BoxLayout(heading, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("ТВОИТЕ СПЕЦИАЛНИ ИЗБОРИ");
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 10));
        eyebrow.setForeground(GOLD);

        JLabel title = new JLabel("Любими");
        title.setFont(new Font("Serif", Font.PLAIN, 36));
        title.setForeground(TEXT);

        JLabel description = new JLabel(
            "Мястото за дрехите, които обичаш най-много."
        );

        description.setFont(new Font("SansSerif", Font.PLAIN, 13));
        description.setForeground(MUTED);

        heading.add(eyebrow);
        heading.add(Box.createVerticalStrut(8));
        heading.add(title);
        heading.add(Box.createVerticalStrut(7));
        heading.add(description);

        JPanel favoritesPanel = new JPanel(new BorderLayout(0, 16));
        favoritesPanel.setBackground(WHITE);
        favoritesPanel.setBorder(new EmptyBorder(22, 22, 18, 22));

        JPanel tableHeading = new JPanel(new BorderLayout());
        tableHeading.setOpaque(false);

        JLabel tableTitle = new JLabel("Твоите любими дрехи");
        tableTitle.setFont(new Font("Serif", Font.BOLD, 22));
        tableTitle.setForeground(TEXT);

        tableHeading.add(tableTitle, BorderLayout.WEST);

        favoritesTableModel = createClothingTableModel();
        favoritesTable = createStyledTable(favoritesTableModel);

        JScrollPane scrollPane = new JScrollPane(favoritesTable);
        scrollPane.setBorder(
            BorderFactory.createLineBorder(new Color(239, 236, 230))
        );

        scrollPane.getViewport().setBackground(WHITE);

        JLabel hint = new JLabel(
            "Натисни ♥, за да премахнеш дреха от любимите."
        );

        hint.setFont(new Font("SansSerif", Font.PLAIN, 11));
        hint.setForeground(MUTED);

        favoritesPanel.add(tableHeading, BorderLayout.NORTH);
        favoritesPanel.add(scrollPane, BorderLayout.CENTER);
        favoritesPanel.add(hint, BorderLayout.SOUTH);

        content.add(heading, BorderLayout.NORTH);
        content.add(favoritesPanel, BorderLayout.CENTER);

        return content;
    }

    // =========================================================
    // ОБЩ МОДЕЛ ЗА ТАБЛИЦИТЕ
    // =========================================================

    private DefaultTableModel createClothingTableModel() {

        String[] columns = {
            "ID",
            "№",
            "Снимка",
            "Любими",
            "Име",
            "Категория",
            "Марка",
            "Размер",
            "Цвят",
            "Цена (€)"
        };

        return new DefaultTableModel(columns, 0) {

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {

                if (columnIndex == 2) {
                    return ImageIcon.class;
                }

                return Object.class;
            }
        };
    }

    // =========================================================
    // ОБЩА ВИЗИЯ И ДЕЙСТВИЯ ЗА ТАБЛИЦИТЕ
    // =========================================================

    private JTable createStyledTable(DefaultTableModel model) {

        JTable table = new JTable(model);

        table.setRowHeight(68);
        table.setFont(new Font("SansSerif", Font.PLAIN, 12));
        table.setForeground(TEXT);
        table.setBackground(WHITE);
        table.setSelectionBackground(new Color(242, 235, 222));
        table.setSelectionForeground(TEXT);
        table.setGridColor(new Color(239, 236, 230));
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setFillsViewportHeight(true);
        table.setAutoCreateRowSorter(true);

        table.setCellSelectionEnabled(false);
        table.setRowSelectionAllowed(true);
        table.setColumnSelectionAllowed(false);
        table.setSelectionMode(
            ListSelectionModel.SINGLE_SELECTION
        );

        table.setFocusable(false);

        JTableHeader header = table.getTableHeader();
        header.setFont(new Font("SansSerif", Font.BOLD, 10));
        header.setForeground(MUTED);
        header.setBackground(new Color(249, 248, 245));
        header.setPreferredSize(new Dimension(0, 38));
        header.setReorderingAllowed(false);

        // Скриваме вътрешното ID.
        table.removeColumn(
            table.getColumnModel().getColumn(0)
        );

        // Ширина на колоните.
        table.getColumnModel().getColumn(0)
            .setPreferredWidth(35);

        table.getColumnModel().getColumn(1)
            .setPreferredWidth(75);

        table.getColumnModel().getColumn(2)
            .setPreferredWidth(55);

        table.getColumnModel().getColumn(2)
            .setCellRenderer(new HeartRenderer());

        table.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {

                int viewRow = table.rowAtPoint(e.getPoint());
                int viewColumn = table.columnAtPoint(e.getPoint());

                if (viewRow < 0 || viewColumn < 0) {
                    return;
                }

                int modelRow =
                    table.convertRowIndexToModel(viewRow);

                int modelColumn =
                    table.convertColumnIndexToModel(viewColumn);

                int id = (int) model.getValueAt(modelRow, 0);

                // Натискане върху сърчицето.
                if (modelColumn == 3 && e.getClickCount() == 1) {
                    toggleFavorite(id);
                    return;
                }

                // Натискане върху снимката.
                if (modelColumn == 2 && e.getClickCount() == 1) {

                    ClothingItem item = findItemById(id);

                    if (item != null) {
                        openImageViewer(item);
                    }

                    return;
                }

                // Двойно натискане - редактиране.
                if (modelColumn != 3
                        && modelColumn != 2
                        && e.getClickCount() == 2
                        && SwingUtilities.isLeftMouseButton(e)) {

                    ClothingItem item = findItemById(id);

                    if (item != null) {
                        showItemDialog(item);
                    }
                }
            }
        });

        return table;
    }

    // =========================================================
    // ВИЗУАЛИЗИРАНЕ НА СЪРЦИЦАТА
    // =========================================================

    private static class HeartRenderer
            extends DefaultTableCellRenderer {

        public HeartRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
            setVerticalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
            JTable table,
            Object value,
            boolean isSelected,
            boolean hasFocus,
            int row,
            int column
        ) {

            super.getTableCellRendererComponent(
                table,
                value,
                isSelected,
                hasFocus,
                row,
                column
            );

            String heart = value == null ? "♡" : value.toString();

            setText(heart);
            setFont(new Font("SansSerif", Font.BOLD, 22));

            if ("♥".equals(heart)) {
                setForeground(HEART);
            } else {
                setForeground(new Color(170, 165, 155));
            }

            setHorizontalAlignment(SwingConstants.CENTER);

            return this;
        }
    }

    // =========================================================
    // ДОБАВЯНЕ И ПРЕМАХВАНЕ ОТ ЛЮБИМИ
    // =========================================================

    private void toggleFavorite(int id) {

        ClothingItem item = findItemById(id);

        if (item == null) {
            return;
        }

        boolean newFavoriteStatus = !item.isFavorite();

        if (clothingDAO.setFavorite(id, newFavoriteStatus)) {
            refreshTable();
        } else {
            JOptionPane.showMessageDialog(
                frame,
                "Неуспешна промяна на любимия артикул.",
                "Грешка",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void refreshFavoritesTable() {

        if (favoritesTableModel == null) {
            return;
        }

        favoritesTableModel.setRowCount(0);

        List<ClothingItem> items = clothingDAO.getFavoriteItems();

        int number = 1;

        for (ClothingItem item : items) {

            favoritesTableModel.addRow(new Object[]{
                item.getId(),
                number++,
                createThumbnail(item.getImagePath()),
                "♥",
                item.getName(),
                item.getCategory(),
                item.getBrand(),
                item.getSize(),
                item.getColor(),
                String.format("%.2f €", item.getPrice())
            });
        }
    }

    // =========================================================
    // ДОБАВЯНЕ И РЕДАКТИРАНЕ НА ДРЕХИ С AI ПРЕМАХВАНЕ НА ФОНА
    // =========================================================

    private void showItemDialog(ClothingItem existingItem) {

        boolean editing = existingItem != null;

        JTextField nameField = new JTextField(
            editing ? safe(existingItem.getName()) : "", 18
        );

        JTextField categoryField = new JTextField(
            editing ? safe(existingItem.getCategory()) : "", 18
        );

        JTextField brandField = new JTextField(
            editing ? safe(existingItem.getBrand()) : "", 18
        );

        JTextField sizeField = new JTextField(
            editing ? safe(existingItem.getSize()) : "", 18
        );

        sizeField.setColumns(25);
        sizeField.setPreferredSize(new Dimension(240, 32));

        JTextField colorField = new JTextField(
            editing ? safe(existingItem.getColor()) : "", 18
        );

        JTextField priceField = new JTextField(
            editing ? String.valueOf(existingItem.getPrice()) : "", 18
        );

        String[] selectedImagePath = {
            editing ? existingItem.getImagePath() : null
        };

        boolean[] processing = {false};

        JLabel imagePathLabel = new JLabel(
            selectedImagePath[0] == null
                ? "Няма избрана снимка"
                : new File(selectedImagePath[0]).getName()
        );

        JButton chooseImageButton = new JButton("Избери снимка");

        JButton saveButton = new JButton("Запази");
        stylePrimaryButton(saveButton);

        JButton cancelButton = new JButton("Отказ");
        styleSecondaryButton(cancelButton);

        JDialog dialog = new JDialog(
            frame,
            editing ? "Редактиране на дреха"
                    : "Добавяне на нова дреха",
            true
        );

        dialog.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        dialog.setLayout(new BorderLayout(10, 10));

        JPanel imagePanel = new JPanel(new BorderLayout(8, 0));
        imagePanel.add(chooseImageButton, BorderLayout.WEST);
        imagePanel.add(imagePathLabel, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridLayout(0, 2, 12, 12));
        form.setBorder(new EmptyBorder(20, 20, 20, 20));

        form.add(new JLabel("Име на дрехата *"));
        form.add(nameField);

        form.add(new JLabel("Категория"));
        form.add(categoryField);

        form.add(new JLabel("Марка"));
        form.add(brandField);

        form.add(new JLabel("Размер"));
        form.add(sizeField);

        form.add(new JLabel("Цвят"));
        form.add(colorField);

        form.add(new JLabel("Цена в евро (€)"));
        form.add(priceField);

        form.add(new JLabel("Снимка"));
        form.add(imagePanel);

        JLabel statusLabel = new JLabel(
            "Избери снимка, за да премахнем автоматично фона."
        );

        statusLabel.setForeground(MUTED);
        statusLabel.setBorder(new EmptyBorder(0, 20, 10, 20));

        JPanel buttonsPanel = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 10, 12)
        );

        buttonsPanel.add(cancelButton);
        buttonsPanel.add(saveButton);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.add(statusLabel, BorderLayout.CENTER);
        bottomPanel.add(buttonsPanel, BorderLayout.SOUTH);

        dialog.add(form, BorderLayout.CENTER);
        dialog.add(bottomPanel, BorderLayout.SOUTH);

        // Избиране на снимка и автоматично премахване на фона.
        chooseImageButton.addActionListener(e -> {

            JFileChooser fileChooser = new JFileChooser();

            fileChooser.setDialogTitle(
                "Избери снимка на дрехата"
            );

            fileChooser.setFileFilter(
                new FileNameExtensionFilter(
                    "Изображения (JPG, PNG, JPEG)",
                    "jpg", "jpeg", "png"
                )
            );

            int result = fileChooser.showOpenDialog(dialog);

            if (result != JFileChooser.APPROVE_OPTION) {
                return;
            }

            File selectedFile = fileChooser.getSelectedFile();

            processing[0] = true;

            chooseImageButton.setEnabled(false);
            saveButton.setEnabled(false);
            cancelButton.setEnabled(false);

            statusLabel.setText(
                "AI премахва фона... Моля, изчакай."
            );

            imagePathLabel.setText(
                "Обработва се: " + selectedFile.getName()
            );

            SwingWorker<String, Void> worker =
                new SwingWorker<>() {

                @Override
                protected String doInBackground() throws Exception {
                    return BackgroundRemovalService.removeBackground(
                        selectedFile
                    );
                }

                @Override
                protected void done() {

                    processing[0] = false;

                    chooseImageButton.setEnabled(true);
                    saveButton.setEnabled(true);
                    cancelButton.setEnabled(true);

                    try {

                        selectedImagePath[0] = get();

                        imagePathLabel.setText(
                            selectedFile.getName() + " ✓"
                        );

                        statusLabel.setText(
                            "Фонът е премахнат успешно!"
                        );

                        statusLabel.setForeground(
                            new Color(55, 125, 75)
                        );

                    } catch (Exception ex) {

                        Throwable cause = ex.getCause();

                        String errorMessage =
                            cause != null
                                ? cause.getMessage()
                                : ex.getMessage();

                        statusLabel.setText(
                            "Неуспешна обработка на снимката."
                        );

                        statusLabel.setForeground(
                            new Color(180, 65, 65)
                        );

                        JOptionPane.showMessageDialog(
                            dialog,
                            "Възникна проблем при премахването на фона:\n"
                                + errorMessage,
                            "Грешка",
                            JOptionPane.ERROR_MESSAGE
                        );
                    }
                }
            };

            worker.execute();
        });

        // Запазване на дрехата.
        saveButton.addActionListener(e -> {

            if (processing[0]) {
                return;
            }

            String name = nameField.getText().trim();

            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(
                    dialog,
                    "Моля, въведи име на дрехата."
                );
                return;
            }

            double price;

            try {

                String enteredPrice = priceField.getText()
                    .trim()
                    .replace(",", ".");

                price = enteredPrice.isEmpty()
                    ? 0.0
                    : Double.parseDouble(enteredPrice);

                if (price < 0) {
                    throw new NumberFormatException();
                }

            } catch (NumberFormatException ex) {

                JOptionPane.showMessageDialog(
                    dialog,
                    "Моля, въведи валидна цена в евро."
                );

                return;
            }

            ClothingItem item = new ClothingItem(
                name,
                emptyToNull(categoryField.getText()),
                emptyToNull(brandField.getText()),
                emptyToNull(sizeField.getText()),
                emptyToNull(colorField.getText()),
                price,
                selectedImagePath[0]
            );

            // Запазваме статуса на любимата дреха при редактиране.
            if (editing) {
                item.setId(existingItem.getId());
                item.setFavorite(existingItem.isFavorite());
            }

            boolean success;

            if (editing) {
                success = clothingDAO.updateItem(item);
            } else {
                success = clothingDAO.addItem(item);
            }

            if (success) {

                dialog.dispose();
                refreshTable();

                JOptionPane.showMessageDialog(
                    frame,
                    editing
                        ? "Дрехата е редактирана успешно!"
                        : "Дрехата е добавена успешно!",
                    "ClosetMuse",
                    JOptionPane.INFORMATION_MESSAGE
                );

            } else {

                JOptionPane.showMessageDialog(
                    dialog,
                    "Операцията не беше успешна. Провери терминала.",
                    "Грешка",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        });

        cancelButton.addActionListener(e -> {
            if (!processing[0]) {
                dialog.dispose();
            }
        });

        dialog.getRootPane().setDefaultButton(saveButton);

        dialog.setSize(650, 540);
        dialog.setMinimumSize(new Dimension(600, 500));
        dialog.setLocationRelativeTo(frame);
        dialog.setVisible(true);
    }

    // =========================================================
    // ПОМОЩНИ МЕТОДИ ЗА ДАННИТЕ
    // =========================================================

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String emptyToNull(String value) {
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ClothingItem findItemById(int id) {

        List<ClothingItem> items = clothingDAO.getAllItems();

        for (ClothingItem item : items) {
            if (item.getId() == id) {
                return item;
            }
        }

        return null;
    }

    private ClothingItem getSelectedItem() {

        int selectedRow = clothingTable.getSelectedRow();

        if (selectedRow == -1) {
            return null;
        }

        int modelRow =
            clothingTable.convertRowIndexToModel(selectedRow);

        int id = (int) tableModel.getValueAt(modelRow, 0);

        return findItemById(id);
    }

    // =========================================================
    // РЕДАКТИРАНЕ И ИЗТРИВАНЕ
    // =========================================================

    private void editSelectedItem() {

        ClothingItem item = getSelectedItem();

        if (item == null) {
            JOptionPane.showMessageDialog(
                frame,
                "Моля, първо избери артикул за редактиране."
            );
            return;
        }

        showItemDialog(item);
    }

    private void deleteSelectedItem() {

        ClothingItem item = getSelectedItem();

        if (item == null) {
            JOptionPane.showMessageDialog(
                frame,
                "Моля, първо избери дреха."
            );
            return;
        }

        int confirmation = JOptionPane.showConfirmDialog(
            frame,
            "Сигурна ли си, че искаш да изтриеш тази дреха?",
            "Потвърждение",
            JOptionPane.YES_NO_OPTION
        );

        if (confirmation == JOptionPane.YES_OPTION) {

            if (clothingDAO.deleteItem(item.getId())) {

                refreshTable();

                JOptionPane.showMessageDialog(
                    frame,
                    "Дрехата е изтрита успешно."
                );

            } else {

                JOptionPane.showMessageDialog(
                    frame,
                    "Дрехата не беше изтрита."
                );
            }
        }
    }

    // =========================================================
    // ОБНОВЯВАНЕ НА ГАРДЕРОБА И СТАТИСТИКАТА
    // =========================================================

    private void refreshTable() {

        if (tableModel == null) {
            return;
        }

        tableModel.setRowCount(0);

        List<ClothingItem> items = clothingDAO.getAllItems();

        double totalValue = 0;
        Set<String> categories = new HashSet<>();

        int visibleNumber = 1;

        for (ClothingItem item : items) {

            tableModel.addRow(new Object[]{
                item.getId(),
                visibleNumber++,
                createThumbnail(item.getImagePath()),
                item.isFavorite() ? "♥" : "♡",
                item.getName(),
                item.getCategory(),
                item.getBrand(),
                item.getSize(),
                item.getColor(),
                String.format("%.2f €", item.getPrice())
            });

            totalValue += item.getPrice();

            if (item.getCategory() != null
                    && !item.getCategory().isBlank()) {

                categories.add(
                    item.getCategory().trim().toLowerCase()
                );
            }
        }

        totalItemsLabel.setText(String.valueOf(items.size()));

        totalValueLabel.setText(
            String.format("%.2f €", totalValue)
        );

        categoryLabel.setText(String.valueOf(categories.size()));

        // Обновяваме опциите във филтрите според актуалния гардероб.
        updateFilterOptions(items);

        // Прилагаме текущите филтри.
        filterTable();

        // Обновяваме и любимите.
        refreshFavoritesTable();
    }

    // =========================================================
    // МИНИАТЮРИ НА СНИМКИТЕ
    // =========================================================

    private ImageIcon createThumbnail(String imagePath) {

        if (imagePath == null || imagePath.isBlank()) {
            return null;
        }

        try {

            File imageFile = ImagePathResolver.resolve(imagePath);

            if (!imageFile.exists()) {
                return null;
            }

            BufferedImage original = ImageIO.read(imageFile);

            if (original == null) {
                return null;
            }

            int boxWidth = 52;
            int boxHeight = 52;

            double scale = Math.min(
                (double) boxWidth / original.getWidth(),
                (double) boxHeight / original.getHeight()
            );

            int width = Math.max(
                1,
                (int) (original.getWidth() * scale)
            );

            int height = Math.max(
                1,
                (int) (original.getHeight() * scale)
            );

            Image scaled = original.getScaledInstance(
                width,
                height,
                Image.SCALE_SMOOTH
            );

            return new ImageIcon(scaled);

        } catch (IOException e) {

            System.err.println(
                "Грешка при зареждане на миниатюрата:"
            );

            e.printStackTrace();
            return null;
        }
    }

    // =========================================================
    // ГОЛЯМ ПРЕГЛЕД НА СНИМКАТА
    // =========================================================

    private void openImageViewer(ClothingItem item) {

        String imagePath = item.getImagePath();

        if (imagePath == null || imagePath.isBlank()) {
            JOptionPane.showMessageDialog(
                frame,
                "За този артикул няма добавена снимка.",
                "Няма снимка",
                JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        File imageFile = ImagePathResolver.resolve(imagePath);

        if (!imageFile.exists()) {
            JOptionPane.showMessageDialog(
                frame,
                "Файлът със снимката не беше намерен.",
                "Липсваща снимка",
                JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        try {

            BufferedImage original = ImageIO.read(imageFile);

            if (original == null) {
                JOptionPane.showMessageDialog(
                    frame,
                    "Файлът не е валидно изображение."
                );
                return;
            }

            JDialog viewer = new JDialog(
                frame,
                safe(item.getName()) + " | ClosetMuse",
                true
            );

            viewer.setDefaultCloseOperation(
                JDialog.DISPOSE_ON_CLOSE
            );

            viewer.setLayout(new BorderLayout(12, 12));
            viewer.getContentPane().setBackground(IVORY);

            JLabel imageLabel = new JLabel("", SwingConstants.CENTER);
            imageLabel.setOpaque(true);
            imageLabel.setBackground(IVORY);
            imageLabel.setBorder(
                new EmptyBorder(15, 15, 15, 15)
            );

            JLabel nameLabel = new JLabel(
                safe(item.getName()),
                SwingConstants.CENTER
            );

            nameLabel.setFont(new Font("Serif", Font.BOLD, 22));
            nameLabel.setForeground(TEXT);
            nameLabel.setBorder(
                new EmptyBorder(12, 10, 0, 10)
            );

            JLabel detailsLabel = new JLabel(
                safe(item.getBrand()) + "   •   " +
                safe(item.getCategory()) + "   •   " +
                String.format("%.2f €", item.getPrice()),
                SwingConstants.CENTER
            );

            detailsLabel.setFont(
                new Font("SansSerif", Font.PLAIN, 12)
            );

            detailsLabel.setForeground(MUTED);

            JButton closeButton = new JButton("Затвори");
            styleSecondaryButton(closeButton);
            closeButton.addActionListener(e -> viewer.dispose());

            JPanel bottom = new JPanel();
            bottom.setOpaque(false);
            bottom.setLayout(
                new BoxLayout(bottom, BoxLayout.Y_AXIS)
            );

            bottom.setBorder(
                new EmptyBorder(0, 10, 15, 10)
            );

            nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            detailsLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
            closeButton.setAlignmentX(Component.CENTER_ALIGNMENT);

            bottom.add(nameLabel);
            bottom.add(Box.createVerticalStrut(5));
            bottom.add(detailsLabel);
            bottom.add(Box.createVerticalStrut(12));
            bottom.add(closeButton);

            imageLabel.setIcon(
                createLargeImageIcon(original, 900, 620)
            );

            viewer.add(imageLabel, BorderLayout.CENTER);
            viewer.add(bottom, BorderLayout.SOUTH);

            viewer.setSize(1000, 780);
            viewer.setMinimumSize(new Dimension(600, 500));
            viewer.setLocationRelativeTo(frame);

            // Esc затваря прозореца.
            viewer.getRootPane().registerKeyboardAction(
                e -> viewer.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW
            );

            viewer.setVisible(true);

        } catch (IOException e) {

            JOptionPane.showMessageDialog(
                frame,
                "Неуспешно зареждане на снимката.",
                "Грешка",
                JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }

    // =========================================================
    // ПРЕОРАЗМЕРЯВАНЕ НА ГОЛЯМАТА СНИМКА
    // =========================================================

    private ImageIcon createLargeImageIcon(
        BufferedImage original,
        int maxWidth,
        int maxHeight
    ) {

        double scale = Math.min(
            (double) maxWidth / original.getWidth(),
            (double) maxHeight / original.getHeight()
        );

        scale = Math.min(scale, 1.0);

        int width = Math.max(
            1,
            (int) (original.getWidth() * scale)
        );

        int height = Math.max(
            1,
            (int) (original.getHeight() * scale)
        );

        Image scaled = original.getScaledInstance(
            width,
            height,
            Image.SCALE_SMOOTH
        );

        return new ImageIcon(scaled);
    }

    // =========================================================
    // СТИЛОВЕ НА БУТОНИТЕ
    // =========================================================

    private void stylePrimaryButton(JButton button) {

        button.setFont(new Font("SansSerif", Font.BOLD, 12));
        button.setForeground(WHITE);
        button.setBackground(DARK);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(false);

        button.setBorder(
            new EmptyBorder(13, 20, 13, 20)
        );

        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleSecondaryButton(JButton button) {

        button.setFont(new Font("SansSerif", Font.PLAIN, 11));
        button.setForeground(TEXT);
        button.setBackground(IVORY);
        button.setOpaque(true);

        button.setBorder(
            BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                    new Color(225, 220, 210)
                ),
                new EmptyBorder(9, 14, 9, 14)
            )
        );

        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
}