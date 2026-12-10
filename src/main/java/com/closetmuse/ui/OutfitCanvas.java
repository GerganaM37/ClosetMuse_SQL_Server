
package com.closetmuse.ui;

import com.closetmuse.model.ClothingItem;
import com.closetmuse.util.ImagePathResolver;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class OutfitCanvas extends JPanel {

    private static final Color IVORY = new Color(248, 246, 241);
    private static final Color GOLD = new Color(190, 155, 95);

    private static final int HANDLE_SIZE = 14;
    private static final int MIN_SIZE = 35;
    private static final int MAX_UNDO = 30;

    private final List<CanvasItem> canvasItems = new ArrayList<>();
    private final Deque<CanvasState> undoHistory = new ArrayDeque<>();

    private CanvasItem selectedItem;

    private boolean moving;
    private boolean resizing;

    private int dragOffsetX;
    private int dragOffsetY;

    private int resizeStartX;
    private int resizeStartY;
    private int resizeStartWidth;
    private int resizeStartHeight;

    public OutfitCanvas() {

        setBackground(IVORY);
        setPreferredSize(new Dimension(650, 570));
        setMinimumSize(new Dimension(400, 400));
        setLayout(null);

        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(
                        new Color(225, 220, 210)
                ),
                new EmptyBorder(10, 10, 10, 10)
        ));

        addMouseListener(new MouseAdapter() {

            @Override
            public void mousePressed(MouseEvent e) {

                CanvasItem clickedItem =
                        findItemAt(e.getX(), e.getY());

                if (clickedItem == null) {
                    selectedItem = null;
                    moving = false;
                    resizing = false;
                    repaint();
                    return;
                }

                selectedItem = clickedItem;

                if (SwingUtilities.isRightMouseButton(e)) {
                    return;
                }

                saveUndoState();

                canvasItems.remove(selectedItem);
                canvasItems.add(selectedItem);

                if (isInsideResizeHandle(
                        selectedItem,
                        e.getX(),
                        e.getY()
                )) {

                    resizing = true;
                    moving = false;

                    resizeStartX = e.getX();
                    resizeStartY = e.getY();

                    resizeStartWidth = selectedItem.width;
                    resizeStartHeight = selectedItem.height;

                } else {

                    moving = true;
                    resizing = false;

                    dragOffsetX = e.getX() - selectedItem.x;
                    dragOffsetY = e.getY() - selectedItem.y;
                }

                repaint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                moving = false;
                resizing = false;
                repaint();
            }

            @Override
            public void mouseClicked(MouseEvent e) {

                if (SwingUtilities.isRightMouseButton(e)) {

                    CanvasItem item =
                            findItemAt(e.getX(), e.getY());

                    if (item != null) {

                        int answer = JOptionPane.showConfirmDialog(
                                OutfitCanvas.this,
                                "Да премахна ли тази дреха от тоалета?",
                                "Премахване",
                                JOptionPane.YES_NO_OPTION
                        );

                        if (answer == JOptionPane.YES_OPTION) {
                            saveUndoState();
                            canvasItems.remove(item);

                            if (selectedItem == item) {
                                selectedItem = null;
                            }

                            repaint();
                        }
                    }
                }
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {

            @Override
            public void mouseDragged(MouseEvent e) {

                if (selectedItem == null) {
                    return;
                }

                if (moving) {
                    moveItem(e.getX(), e.getY());
                }

                if (resizing) {
                    resizeItem(e.getX(), e.getY());
                }

                repaint();
            }

            @Override
            public void mouseMoved(MouseEvent e) {

                CanvasItem item =
                        findItemAt(e.getX(), e.getY());

                if (item != null &&
                        isInsideResizeHandle(item, e.getX(), e.getY())) {

                    setCursor(Cursor.getPredefinedCursor(
                            Cursor.SE_RESIZE_CURSOR
                    ));

                } else if (item != null) {

                    setCursor(Cursor.getPredefinedCursor(
                            Cursor.MOVE_CURSOR
                    ));

                } else {

                    setCursor(Cursor.getDefaultCursor());
                }
            }
        });
    }

    private void saveUndoState() {

        List<ItemState> snapshot = new ArrayList<>();

        for (CanvasItem item : canvasItems) {
            snapshot.add(new ItemState(
                    item.item,
                    item.originalImage,
                    item.x,
                    item.y,
                    item.width,
                    item.height,
                    item.angle
            ));
        }

        int selectedIndex = canvasItems.indexOf(selectedItem);

        undoHistory.push(new CanvasState(snapshot, selectedIndex));

        while (undoHistory.size() > MAX_UNDO) {
            undoHistory.removeLast();
        }
    }

    public void undo() {

        if (undoHistory.isEmpty()) {
            Toolkit.getDefaultToolkit().beep();
            return;
        }

        CanvasState previous = undoHistory.pop();

        canvasItems.clear();

        for (ItemState state : previous.items) {
            canvasItems.add(new CanvasItem(
                    state.item,
                    state.originalImage,
                    state.x,
                    state.y,
                    state.width,
                    state.height,
                    state.angle
            ));
        }

        selectedItem = null;

        if (previous.selectedIndex >= 0
                && previous.selectedIndex < canvasItems.size()) {
            selectedItem = canvasItems.get(previous.selectedIndex);
        }

        repaint();
    }

    public boolean hasSelection() {
        return selectedItem != null;
    }

    public void rotateSelected(int degrees) {

        if (selectedItem == null) {
            showSelectMessage();
            return;
        }

        saveUndoState();

        selectedItem.angle =
                (selectedItem.angle + degrees) % 360;

        repaint();
    }

    public void bringSelectedToFront() {

        if (selectedItem == null) {
            showSelectMessage();
            return;
        }

        saveUndoState();

        canvasItems.remove(selectedItem);
        canvasItems.add(selectedItem);

        repaint();
    }

    public void sendSelectedToBack() {

        if (selectedItem == null) {
            showSelectMessage();
            return;
        }

        saveUndoState();

        canvasItems.remove(selectedItem);
        canvasItems.add(0, selectedItem);

        repaint();
    }

    private void showSelectMessage() {
        JOptionPane.showMessageDialog(
                this,
                "Първо избери дреха от платното.",
                "Няма избрана дреха",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    public void addItem(ClothingItem item) {

        if (item == null ||
                item.getImagePath() == null ||
                item.getImagePath().isBlank()) {

            JOptionPane.showMessageDialog(
                    this,
                    "Тази дреха няма снимка.",
                    "Липсваща снимка",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        try {

            File file = ImagePathResolver.resolve(item.getImagePath());

            if (!file.exists()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Снимката не беше намерена.",
                        "Грешка",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }

            BufferedImage image = ImageIO.read(file);

            if (image == null) {
                return;
            }

            int maxWidth = 180;
            int maxHeight = 230;

            double scale = Math.min(
                    (double) maxWidth / image.getWidth(),
                    (double) maxHeight / image.getHeight()
            );

            scale = Math.min(scale, 1.0);

            int width = Math.max(
                    1,
                    (int) (image.getWidth() * scale)
            );

            int height = Math.max(
                    1,
                    (int) (image.getHeight() * scale)
            );

            saveUndoState();

            CanvasItem canvasItem = new CanvasItem(
                    item,
                    image,
                    Math.max(10, (getWidth() - width) / 2),
                    Math.max(10, (getHeight() - height) / 2),
                    width,
                    height,
                    0
            );

            canvasItems.add(canvasItem);
            selectedItem = canvasItem;

            repaint();

        } catch (Exception e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Неуспешно зареждане на снимката.",
                    "Грешка",
                    JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }

    private void moveItem(int mouseX, int mouseY) {

        selectedItem.x = Math.max(
                0,
                Math.min(
                        getWidth() - selectedItem.width,
                        mouseX - dragOffsetX
                )
        );

        selectedItem.y = Math.max(
                0,
                Math.min(
                        getHeight() - selectedItem.height,
                        mouseY - dragOffsetY
                )
        );
    }

    private void resizeItem(int mouseX, int mouseY) {

        int deltaX = mouseX - resizeStartX;
        int deltaY = mouseY - resizeStartY;

        double aspectRatio =
                (double) resizeStartWidth / resizeStartHeight;

        int newWidth;
        int newHeight;

        if (Math.abs(deltaX) >= Math.abs(deltaY)) {
            newWidth = resizeStartWidth + deltaX;
            newHeight = (int) (newWidth / aspectRatio);
        } else {
            newHeight = resizeStartHeight + deltaY;
            newWidth = (int) (newHeight * aspectRatio);
        }

        newWidth = Math.max(MIN_SIZE, newWidth);
        newHeight = Math.max(MIN_SIZE, newHeight);

        double scale = Math.min(
                (double) (getWidth() - selectedItem.x) / newWidth,
                (double) (getHeight() - selectedItem.y) / newHeight
        );

        scale = Math.min(scale, 1.0);

        newWidth = Math.max(MIN_SIZE, (int) (newWidth * scale));
        newHeight = Math.max(MIN_SIZE, (int) (newHeight * scale));

        selectedItem.width = newWidth;
        selectedItem.height = newHeight;
    }

    private boolean isInsideResizeHandle(
            CanvasItem item,
            int mouseX,
            int mouseY
    ) {

        int handleX = item.x + item.width - HANDLE_SIZE;
        int handleY = item.y + item.height - HANDLE_SIZE;

        return mouseX >= handleX
                && mouseX <= handleX + HANDLE_SIZE
                && mouseY >= handleY
                && mouseY <= handleY + HANDLE_SIZE;
    }

    private CanvasItem findItemAt(int x, int y) {

        for (int i = canvasItems.size() - 1; i >= 0; i--) {

            CanvasItem item = canvasItems.get(i);

            if (x >= item.x &&
                    x <= item.x + item.width &&
                    y >= item.y &&
                    y <= item.y + item.height) {
                return item;
            }
        }

        return null;
    }

    public void clearCanvas() {

        if (canvasItems.isEmpty()) {
            return;
        }

        saveUndoState();

        canvasItems.clear();
        selectedItem = null;

        repaint();
    }

    public List<ClothingItem> getSelectedItems() {

        List<ClothingItem> items = new ArrayList<>();

        for (CanvasItem canvasItem : canvasItems) {
            items.add(canvasItem.item);
        }

        return items;
    }

    @Override
    protected void paintComponent(Graphics g) {

        super.paintComponent(g);

        Graphics2D g2 = (Graphics2D) g.create();

        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON
        );

        g2.setRenderingHint(
                RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_BILINEAR
        );

        g2.setColor(new Color(235, 231, 222));

        for (int x = 20; x < getWidth(); x += 25) {
            for (int y = 20; y < getHeight(); y += 25) {
                g2.fillOval(x, y, 2, 2);
            }
        }

        if (canvasItems.isEmpty()) {

            g2.setColor(GOLD);
            g2.setFont(new Font("Serif", Font.PLAIN, 25));

            String message = "Твоят следващ любим тоалет";

            FontMetrics fm = g2.getFontMetrics();

            int x = (getWidth() - fm.stringWidth(message)) / 2;
            int y = getHeight() / 2;

            g2.drawString(message, x, y);

            g2.setColor(new Color(145, 140, 130));
            g2.setFont(new Font("SansSerif", Font.PLAIN, 12));

            String hint = "Добави дрехи и ги подреди с мишката";

            fm = g2.getFontMetrics();
            x = (getWidth() - fm.stringWidth(hint)) / 2;

            g2.drawString(hint, x, y + 28);
        }

        for (CanvasItem item : canvasItems) {

            Graphics2D itemGraphics = (Graphics2D) g2.create();

            double centerX = item.x + item.width / 2.0;
            double centerY = item.y + item.height / 2.0;

            itemGraphics.rotate(
                    Math.toRadians(item.angle),
                    centerX,
                    centerY
            );

            itemGraphics.drawImage(
                    item.originalImage,
                    item.x,
                    item.y,
                    item.width,
                    item.height,
                    this
            );

            itemGraphics.dispose();

            if (item == selectedItem) {

                g2.setColor(GOLD);
                g2.setStroke(new BasicStroke(2));

                g2.drawRect(
                        item.x - 3,
                        item.y - 3,
                        item.width + 6,
                        item.height + 6
                );

                int handleX =
                        item.x + item.width - HANDLE_SIZE / 2;

                int handleY =
                        item.y + item.height - HANDLE_SIZE / 2;

                g2.setColor(GOLD);

                g2.fillRoundRect(
                        handleX,
                        handleY,
                        HANDLE_SIZE,
                        HANDLE_SIZE,
                        5,
                        5
                );

                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.5f));

                g2.drawRoundRect(
                        handleX + 3,
                        handleY + 3,
                        HANDLE_SIZE - 6,
                        HANDLE_SIZE - 6,
                        3,
                        3
                );
            }
        }

        g2.dispose();
    }

    private static class CanvasItem {

        private final ClothingItem item;
        private final BufferedImage originalImage;

        private int x;
        private int y;
        private int width;
        private int height;
        private int angle;

        private CanvasItem(
                ClothingItem item,
                BufferedImage originalImage,
                int x,
                int y,
                int width,
                int height,
                int angle
        ) {
            this.item = item;
            this.originalImage = originalImage;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.angle = angle;
        }
    }

    private static class ItemState {

        private final ClothingItem item;
        private final BufferedImage originalImage;
        private final int x;
        private final int y;
        private final int width;
        private final int height;
        private final int angle;

        private ItemState(
                ClothingItem item,
                BufferedImage originalImage,
                int x,
                int y,
                int width,
                int height,
                int angle
        ) {
            this.item = item;
            this.originalImage = originalImage;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.angle = angle;
        }
    }

    private static class CanvasState {

        private final List<ItemState> items;
        private final int selectedIndex;

        private CanvasState(List<ItemState> items, int selectedIndex) {
            this.items = items;
            this.selectedIndex = selectedIndex;
        }
    }
}
