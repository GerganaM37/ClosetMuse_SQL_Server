
package com.closetmuse.ui;

import com.closetmuse.dao.ClothingDAO;
import com.closetmuse.dao.OutfitDAO;
import com.closetmuse.model.ClothingItem;
import com.closetmuse.model.Outfit;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.util.List;

public class OutfitEditorPanel extends JPanel {

    private static final Color DARK = new Color(31, 30, 28);
    private static final Color GOLD = new Color(190, 155, 95);
    private static final Color IVORY = new Color(248, 246, 241);
    private static final Color TEXT = new Color(55, 53, 49);
    private static final Color MUTED = new Color(135, 130, 120);

    private final ClothingDAO clothingDAO = new ClothingDAO();
    private final OutfitDAO outfitDAO = new OutfitDAO();

    private final OutfitCanvas canvas = new OutfitCanvas();

    private final DefaultListModel<ClothingItem> clothingModel =
            new DefaultListModel<>();

    private final DefaultListModel<Outfit> outfitModel =
            new DefaultListModel<>();

    private JList<ClothingItem> clothingList;
    private JList<Outfit> outfitList;
    private JTextField outfitNameField;

    public OutfitEditorPanel() {

        setLayout(new BorderLayout(18, 18));
        setBackground(IVORY);
        setBorder(new EmptyBorder(30, 30, 25, 30));

        add(createHeader(), BorderLayout.NORTH);
        add(createWorkspace(), BorderLayout.CENTER);

        refreshClothing();
        refreshOutfits();

        // Обновяваме списъците при повторно отваряне на страницата.
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0
                    && isShowing()) {

                SwingUtilities.invokeLater(() -> {
                    refreshClothing();
                    refreshOutfits();
                });
            }
        });
    }

    private JPanel createHeader() {

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        JLabel eyebrow = new JLabel("ТВОЯТА ЛИЧНА СТИЛИСТКА");
        eyebrow.setFont(new Font("SansSerif", Font.BOLD, 10));
        eyebrow.setForeground(GOLD);

        JLabel title = new JLabel("Създай своя тоалет");
        title.setFont(new Font("Serif", Font.PLAIN, 34));
        title.setForeground(TEXT);

        JLabel description = new JLabel(
                "Комбинирай любимите си дрехи и създай своята следваща визия."
        );
        description.setFont(new Font("SansSerif", Font.PLAIN, 12));
        description.setForeground(MUTED);

        header.add(eyebrow);
        header.add(Box.createVerticalStrut(7));
        header.add(title);
        header.add(Box.createVerticalStrut(6));
        header.add(description);

        return header;
    }

    private JPanel createWorkspace() {

        JPanel workspace = new JPanel(new BorderLayout(15, 0));
        workspace.setOpaque(false);

        workspace.add(createClothingPanel(), BorderLayout.WEST);
        workspace.add(createCanvasPanel(), BorderLayout.CENTER);
        workspace.add(createSavedOutfitsPanel(), BorderLayout.EAST);

        return workspace;
    }

    private JPanel createClothingPanel() {

        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(205, 0));
        panel.setBorder(new EmptyBorder(15, 12, 15, 12));

        JLabel title = new JLabel("МОИТЕ ДРЕХИ");
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        title.setForeground(GOLD);

        clothingList = new JList<>(clothingModel);
        clothingList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        clothingList.setBackground(Color.WHITE);
        clothingList.setForeground(TEXT);
        clothingList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        clothingList.setFixedCellHeight(42);

        clothingList.setCellRenderer((list, item, index, selected, focus) -> {

            JLabel label = new JLabel(
                    item.getName() + "  ·  " +
                    (item.getCategory() == null
                            ? "Без категория"
                            : item.getCategory())
            );

            label.setOpaque(true);
            label.setBorder(new EmptyBorder(8, 7, 8, 7));
            label.setFont(new Font("SansSerif", Font.PLAIN, 11));
            label.setBackground(selected
                    ? new Color(242, 235, 222)
                    : Color.WHITE);
            label.setForeground(TEXT);

            return label;
        });

        JScrollPane scroll = new JScrollPane(clothingList);
        scroll.setBorder(BorderFactory.createLineBorder(
                new Color(239, 236, 230)
        ));

        JButton addButton = new JButton("+ Добави на платното");
        stylePrimaryButton(addButton);
        addButton.addActionListener(e -> addSelectedClothing());

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(addButton, BorderLayout.CENTER);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createCanvasPanel() {

        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);

        JLabel title = new JLabel("РАБОТНО ПЛАТНО");
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        title.setForeground(GOLD);

        // Инструменти за редактиране.
        JPanel toolbar = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 5, 3)
        );
        toolbar.setOpaque(false);

        JButton rotateLeftButton = new JButton("↶ 15°");
        styleSecondaryButton(rotateLeftButton);
        rotateLeftButton.setToolTipText("Завърти наляво");
        rotateLeftButton.addActionListener(
                e -> canvas.rotateSelected(-15)
        );

        JButton rotateRightButton = new JButton("↷ 15°");
        styleSecondaryButton(rotateRightButton);
        rotateRightButton.setToolTipText("Завърти надясно");
        rotateRightButton.addActionListener(
                e -> canvas.rotateSelected(15)
        );

        JButton frontButton = new JButton("На преден план");
        styleSecondaryButton(frontButton);
        frontButton.addActionListener(
                e -> canvas.bringSelectedToFront()
        );

        JButton backButton = new JButton("На заден план");
        styleSecondaryButton(backButton);
        backButton.addActionListener(
                e -> canvas.sendSelectedToBack()
        );

        JButton undoButton = new JButton("↶ Undo");
        styleSecondaryButton(undoButton);
        undoButton.setToolTipText("Върни последното действие");
        undoButton.addActionListener(e -> canvas.undo());

        toolbar.add(rotateLeftButton);
        toolbar.add(rotateRightButton);
        toolbar.add(frontButton);
        toolbar.add(backButton);
        toolbar.add(undoButton);

        JScrollPane scroll = new JScrollPane(canvas);
        scroll.setBorder(BorderFactory.createLineBorder(
                new Color(225, 220, 210)
        ));
        scroll.getViewport().setBackground(IVORY);

        JPanel canvasArea = new JPanel(new BorderLayout(0, 8));
        canvasArea.setOpaque(false);
        canvasArea.add(toolbar, BorderLayout.NORTH);
        canvasArea.add(scroll, BorderLayout.CENTER);

        JPanel controls = new JPanel(new BorderLayout(8, 0));
        controls.setOpaque(false);

        outfitNameField = new JTextField();
        outfitNameField.setFont(new Font("SansSerif", Font.PLAIN, 12));
        outfitNameField.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(225, 220, 210)
                ),
                new EmptyBorder(9, 10, 9, 10)
        ));
        outfitNameField.setToolTipText(
                "Например: Casual Friday"
        );

        JButton clearButton = new JButton("Изчисти");
        styleSecondaryButton(clearButton);
        clearButton.addActionListener(e -> canvas.clearCanvas());

        JButton saveButton = new JButton("Запази тоалета");
        stylePrimaryButton(saveButton);
        saveButton.addActionListener(e -> saveOutfit());

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 6, 0)
        );
        buttons.setOpaque(false);
        buttons.add(clearButton);
        buttons.add(saveButton);

        controls.add(outfitNameField, BorderLayout.CENTER);
        controls.add(buttons, BorderLayout.EAST);

        panel.add(title, BorderLayout.NORTH);
        panel.add(canvasArea, BorderLayout.CENTER);
        panel.add(controls, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel createSavedOutfitsPanel() {

        JPanel panel = new JPanel(new BorderLayout(8, 12));
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(190, 0));
        panel.setBorder(new EmptyBorder(15, 12, 15, 12));

        JLabel title = new JLabel("ЗАПАЗЕНИ ТОАЛЕТИ");
        title.setFont(new Font("SansSerif", Font.BOLD, 10));
        title.setForeground(GOLD);

        outfitList = new JList<>(outfitModel);
        outfitList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        outfitList.setFont(new Font("SansSerif", Font.PLAIN, 12));
        outfitList.setForeground(TEXT);
        outfitList.setBackground(Color.WHITE);
        outfitList.setFixedCellHeight(38);

        outfitList.setCellRenderer((list, outfit, index, selected, focus) -> {

            JLabel label = new JLabel(outfit.getName());
            label.setOpaque(true);
            label.setBorder(new EmptyBorder(8, 7, 8, 7));
            label.setBackground(selected
                    ? new Color(242, 235, 222)
                    : Color.WHITE);
            label.setForeground(TEXT);

            return label;
        });

        JScrollPane scroll = new JScrollPane(outfitList);
        scroll.setBorder(BorderFactory.createLineBorder(
                new Color(239, 236, 230)
        ));

        JButton loadButton = new JButton("Отвори");
        styleSecondaryButton(loadButton);
        loadButton.addActionListener(e -> loadSelectedOutfit());

        JButton deleteButton = new JButton("Изтрий");
        styleSecondaryButton(deleteButton);
        deleteButton.addActionListener(e -> deleteSelectedOutfit());

        JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 7));
        buttons.setOpaque(false);
        buttons.add(loadButton);
        buttons.add(deleteButton);

        panel.add(title, BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buttons, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshClothing() {

        clothingModel.clear();

        List<ClothingItem> items = clothingDAO.getAllItems();

        for (ClothingItem item : items) {
            clothingModel.addElement(item);
        }

        clothingList.revalidate();
        clothingList.repaint();
    }

    private void refreshOutfits() {

        outfitModel.clear();

        for (Outfit outfit : outfitDAO.getAllOutfits()) {
            outfitModel.addElement(outfit);
        }

        outfitList.revalidate();
        outfitList.repaint();
    }

    private void addSelectedClothing() {

        ClothingItem item = clothingList.getSelectedValue();

        if (item == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Първо избери дреха от списъка.",
                    "Няма избрана дреха",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        canvas.addItem(item);
    }

    private void saveOutfit() {

        String name = outfitNameField.getText().trim();
        List<ClothingItem> items = canvas.getSelectedItems();

        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Въведи име на тоалета."
            );
            outfitNameField.requestFocus();
            return;
        }

        if (items.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Добави поне една дреха на платното."
            );
            return;
        }

        boolean success = outfitDAO.saveOutfit(name, items);

        if (success) {

            refreshOutfits();
            outfitNameField.setText("");

            JOptionPane.showMessageDialog(
                    this,
                    "Твоят тоалет е запазен успешно!",
                    "ClosetMuse",
                    JOptionPane.INFORMATION_MESSAGE
            );

        } else {

            JOptionPane.showMessageDialog(
                    this,
                    "Тоалетът не беше запазен. Провери терминала.",
                    "Грешка",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void loadSelectedOutfit() {

        Outfit outfit = outfitList.getSelectedValue();

        if (outfit == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Избери тоалет от списъка."
            );
            return;
        }

        canvas.clearCanvas();

        List<ClothingItem> items =
                outfitDAO.getItemsForOutfit(outfit.getId());

        for (ClothingItem item : items) {
            canvas.addItem(item);
        }

        outfitNameField.setText(outfit.getName());
    }

    private void deleteSelectedOutfit() {

        Outfit outfit = outfitList.getSelectedValue();

        if (outfit == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Избери тоалет за изтриване."
            );
            return;
        }

        int answer = JOptionPane.showConfirmDialog(
                this,
                "Сигурна ли си, че искаш да изтриеш \"" +
                        outfit.getName() + "\"?",
                "Изтриване на тоалет",
                JOptionPane.YES_NO_OPTION
        );

        if (answer == JOptionPane.YES_OPTION) {

            if (outfitDAO.deleteOutfit(outfit.getId())) {
                refreshOutfits();
                canvas.clearCanvas();
                outfitNameField.setText("");
            } else {
                JOptionPane.showMessageDialog(
                        this,
                        "Тоалетът не беше изтрит."
                );
            }
        }
    }

    private void stylePrimaryButton(JButton button) {

        button.setFont(new Font("SansSerif", Font.BOLD, 11));
        button.setForeground(Color.WHITE);
        button.setBackground(DARK);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setBorder(new EmptyBorder(11, 12, 11, 12));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    private void styleSecondaryButton(JButton button) {

        button.setFont(new Font("SansSerif", Font.PLAIN, 11));
        button.setForeground(TEXT);
        button.setBackground(IVORY);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(225, 220, 210)
                ),
                new EmptyBorder(8, 10, 8, 10)
        ));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }
}
