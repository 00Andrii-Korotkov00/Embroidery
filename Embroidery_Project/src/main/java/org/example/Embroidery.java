package org.example;

import acm.program.GraphicsProgram;
import acm.graphics.GLine;
import acm.graphics.GRect;
import acm.graphics.GLabel;

import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

import javax.imageio.ImageIO;
import javax.swing.JFileChooser;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.swing.JCheckBox;

import javax.swing.JColorChooser;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.SpinnerNumberModel;
import javax.swing.JPanel;
import javax.swing.JLabel;

public class Embroidery extends GraphicsProgram {

    private static final int CELL_SIZE = 20;

    private static final int CROSS_PADDING = 5;
    private static final int CROSS_THICKNESS = 3;

    private static final int ROWS = 31;
    private static final int COLS = 55;

    public static final int APPLICATION_WIDTH = (COLS * CELL_SIZE) + 20;       // Ширина
    public static final int APPLICATION_HEIGHT = (ROWS * CELL_SIZE) + 100;       // Висота


    private Color[][] grid;
    private Color currentColor = Color.BLACK;

    private boolean isEditorStarted = false;
    private boolean symHorizontal = false;
    private boolean symVertical = false;
    private GRect btnCreateBox;

    private int rows = ROWS;
    private int cols = COLS;

    private Color[][] fragment = null;
    private int fragRows = 0;
    private int fragCols = 0;

    private boolean isSelectingFragment = false;
    private int fragSelStartRow = -1, fragSelStartCol = -1;
    private int fragSelEndRow   = -1, fragSelEndCol   = -1;
    private GRect selectionOverlay = null;

    public static void main(String[] args) {
        new Embroidery().start();
    }

    @Override
    public void init() {
        setTitle("Редактор вишивки - Андрій Коротков");
        addMouseListeners();
    }

    @Override
    public void run() {
        showStartScreen();
    }


    // Стартове меню
    private void showStartScreen() {
        removeAll();
        int cx = getWidth() / 2;
        int cy = getHeight() / 2;

        GLabel title = new GLabel("ПІКСЕЛЬНА ВИШИВКА.");
        title.setFont(new Font("SansSerif", Font.BOLD, 40));
        title.setColor(Color.RED);
        add(title, cx - title.getWidth() / 2, cy - 100);

        GLabel desc = new GLabel("Створюйте власні орнаменти та малюйте хрестиком.");
        desc.setFont(new Font("SansSerif", Font.PLAIN, 16));
        add(desc, cx - desc.getWidth() / 2, cy - 40);

        int btnWidth = 200;
        int btnHeight = 50;
        int btnX = cx - btnWidth / 2;
        int btnY = cy + 20;

        btnCreateBox = new GRect(btnX, btnY, btnWidth, btnHeight);
        btnCreateBox.setFilled(true);
        btnCreateBox.setFillColor(Color.BLACK);
        add(btnCreateBox);

        GLabel btnLabel = new GLabel("СТВОРИТИ");
        btnLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        btnLabel.setColor(Color.WHITE);
        add(btnLabel, cx - btnLabel.getWidth() / 2, btnY + 35);

        drawNamePattern(cx - 210, cy + 120);

        GLabel authorLabel = new GLabel("by Коротков Андрій");
        authorLabel.setFont(new Font("SansSerif", Font.ITALIC, 14));
        authorLabel.setColor(Color.GRAY);
        add(authorLabel, cx - authorLabel.getWidth() / 2, getHeight() - 30);
    }



    // Метод для запуску редактора
    private void startEditor() {
        isEditorStarted = true;
        removeAll();

        askGridDimensions();

        grid = new Color[rows][cols];

        loadNamePatternIntoGrid();

        JButton btnEraser = new JButton("Гумка");
        btnEraser.addActionListener(e -> currentColor = null);

        JButton btnClear = new JButton("Очистити все");
        btnClear.addActionListener(e -> {
            grid = new Color[rows][cols];
            renderCanvas();
        });

        JButton btnSave = new JButton("Зберегти PNG");
        btnSave.addActionListener(e -> saveToPNG());
        add(btnSave, NORTH);

        add(btnEraser, NORTH);
        add(btnClear, NORTH);

        JCheckBox chkHoriz = new JCheckBox("Горизонтальна симетрія");
        chkHoriz.addActionListener(e -> symHorizontal = chkHoriz.isSelected());

        JCheckBox chkVert = new JCheckBox("Вертикальна симетрія");
        chkVert.addActionListener(e -> symVertical = chkVert.isSelected());

        add(chkHoriz, NORTH);
        add(chkVert, NORTH);

        JButton btnLoad = new JButton("Відкрити PNG");
        btnLoad.addActionListener(e -> loadFromPNG());
        add(btnLoad, NORTH);

        JButton btnCustomColor = new JButton("Власний колір");
        btnCustomColor.addActionListener(e -> {
            Color chosen = JColorChooser.showDialog(
                    null, "Оберіть колір", currentColor != null ? currentColor : Color.BLACK);
            if (chosen != null) currentColor = chosen;
        });
        add(btnCustomColor, NORTH);

        JButton btnSelectFrag = new JButton("Виділити фрагмент");
        btnSelectFrag.addActionListener(e -> {
            isSelectingFragment = true;
            fragSelStartRow = -1; fragSelStartCol = -1;
            fragSelEndRow   = -1; fragSelEndCol   = -1;
            selectionOverlay = null;
        });
        add(btnSelectFrag, NORTH);

        JButton btnDuplicate = new JButton("Дублювати фрагмент");
        btnDuplicate.addActionListener(e -> duplicateFragment());
        add(btnDuplicate, NORTH);

        renderCanvas();
    }



    // Метод для малювання сітки та хрестиків
    private void renderCanvas() {
        removeAll();

        for (int r = 0; r <= rows; r++) {
            GLine hLine = new GLine(0, r * CELL_SIZE, cols * CELL_SIZE, r * CELL_SIZE);
            hLine.setColor(Color.LIGHT_GRAY);
            add(hLine);
        }

        for (int c = 0; c <= cols; c++) {
            GLine vLine = new GLine(c * CELL_SIZE, 0, c * CELL_SIZE, rows * CELL_SIZE);
            vLine.setColor(Color.LIGHT_GRAY);
            add(vLine);
        }

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (grid[r][c] != null) {
                    drawCross(r, c, grid[r][c]);
                }
            }
        }
    }




    // Малює хрестик у заданій клітинці з певним кольором
    private void drawCross(int row, int col, Color color) {
        int startX = (col * CELL_SIZE) + CROSS_PADDING;
        int startY = (row * CELL_SIZE) + CROSS_PADDING;
        int endX = (col * CELL_SIZE) + CELL_SIZE - CROSS_PADDING;
        int endY = (row * CELL_SIZE) + CELL_SIZE - CROSS_PADDING;

        int halfThick = CROSS_THICKNESS / 2;

        for (int offset = -halfThick; offset <= halfThick; offset++) {
            GLine line1 = new GLine(startX + offset, startY, endX + offset, endY);
            line1.setColor(color);
            add(line1);

            GLine line2 = new GLine(startX + offset, endY, endX + offset, startY);
            line2.setColor(color);
            add(line2);
        }
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (!isEditorStarted) {
            if (btnCreateBox != null && btnCreateBox.contains(e.getX(), e.getY())) {
                startEditor();
            }
            return;
        }

        if (isSelectingFragment) {
            int col = e.getX() / CELL_SIZE;
            int row = e.getY() / CELL_SIZE;
            if (row >= 0 && row < rows && col >= 0 && col < cols) {
                fragSelStartRow = row;
                fragSelStartCol = col;
                fragSelEndRow   = row;
                fragSelEndCol   = col;
                drawSelectionOverlay(row, col, row, col);
            }
            return;
        }

        processMouseClick(e.getX(), e.getY());
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (!isEditorStarted) return;

        if (isSelectingFragment) {
            int col = Math.max(0, Math.min(e.getX() / CELL_SIZE, cols - 1));
            int row = Math.max(0, Math.min(e.getY() / CELL_SIZE, rows - 1));
            fragSelEndRow = row;
            fragSelEndCol = col;
            drawSelectionOverlay(fragSelStartRow, fragSelStartCol, fragSelEndRow, fragSelEndCol);
            return;
        }

        processMouseClick(e.getX(), e.getY());
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (!isEditorStarted || !isSelectingFragment) return;

        int col = Math.max(0, Math.min(e.getX() / CELL_SIZE, cols - 1));
        int row = Math.max(0, Math.min(e.getY() / CELL_SIZE, rows - 1));
        fragSelEndRow = row;
        fragSelEndCol = col;

        int r1 = Math.min(fragSelStartRow, fragSelEndRow);
        int r2 = Math.max(fragSelStartRow, fragSelEndRow);
        int c1 = Math.min(fragSelStartCol, fragSelEndCol);
        int c2 = Math.max(fragSelStartCol, fragSelEndCol);

        fragRows = r2 - r1 + 1;
        fragCols = c2 - c1 + 1;
        fragment = new Color[fragRows][fragCols];
        for (int r = r1; r <= r2; r++) {
            for (int c = c1; c <= c2; c++) {
                fragment[r - r1][c - c1] = grid[r][c];
            }
        }

        isSelectingFragment = false;
        selectionOverlay = null;
        renderCanvas();

        JOptionPane.showMessageDialog(null,
                "Фрагмент " + fragRows + "×" + fragCols + " збережено!\n"
                        + "Тепер натисніть «Дублювати фрагмент».");
    }




    // Обробляє кліки миші для малювання або стирання хрестиків
    private void processMouseClick(int x, int y) {
        int col = x / CELL_SIZE;
        int row = y / CELL_SIZE;

        if (row >= 0 && row < rows && col >= 0 && col < cols) {
            applyColorToCell(row, col);

            if (symHorizontal) applyColorToCell(row, cols - 1 - col);
            if (symVertical) applyColorToCell(rows - 1 - row, col);
            if (symHorizontal && symVertical) applyColorToCell(rows - 1 - row, cols - 1 - col);
        }
    }

    private void applyColorToCell(int r, int c) {
        if (grid[r][c] != currentColor) {
            grid[r][c] = currentColor;
            updateCell(r, c);
        }
    }




    // Оновлює конкретну клітинку після зміни її стану
    private void updateCell(int row, int col) {
        int x = col * CELL_SIZE;
        int y = row * CELL_SIZE;

        GRect bg = new GRect(x, y, CELL_SIZE, CELL_SIZE);
        bg.setFilled(true);
        bg.setColor(Color.WHITE);
        add(bg);

        GRect border = new GRect(x, y, CELL_SIZE, CELL_SIZE);
        border.setColor(Color.LIGHT_GRAY);
        add(border);

        if (grid[row][col] != null) {
            drawCross(row, col, grid[row][col]);
        }
    }


    // Малює ім'я хрестиком для початкового екрану
    private void drawNamePattern(int startX, int startY) {
        String[] namePattern = {
                "                        X   ",
                " XX  X  X  XX  XXX   X  X  X",
                "X  X X  X  X X X  X  X  X XX",
                "XXXX XXXX  X X XXX   X  XX X",
                "X  X X  X XXXX X     X  X  X",
                "X  X X  X X  X X     X  X  X"
        };
        int size = 15;

        for (int r = 0; r < namePattern.length; r++) {
            for (int c = 0; c < namePattern[r].length(); c++) {
                if (namePattern[r].charAt(c) == 'X') {
                    for (int offset = -1; offset <= 1; offset++) {
                        int x = startX + c * size;
                        int y = startY + r * size;
                        GLine l1 = new GLine(x + 2 + offset, y + 2, x + size - 2 + offset, y + size - 2);
                        l1.setColor(Color.RED);
                        add(l1);
                        GLine l2 = new GLine(x + 2 + offset, y + size - 2, x + size - 2 + offset, y + 2);
                        l2.setColor(Color.RED);
                        add(l2);
                    }
                }
            }
        }
    }



    // Зберігає поточний малюнок у PNG файл
    private void saveToPNG() {
        JFileChooser fileChooser = new JFileChooser();
        if (fileChooser.showSaveDialog(null) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            String path = file.getAbsolutePath();
            if (!path.toLowerCase().endsWith(".png")) path += ".png";

            BufferedImage image = new BufferedImage(cols, rows, BufferedImage.TYPE_INT_ARGB);
            for (int r = 0; r < rows; r++) {
                for (int c = 0; c < cols; c++) {
                    Color color = (grid[r][c] != null) ? grid[r][c] : Color.WHITE;
                    image.setRGB(c, r, color.getRGB());
                }
            }

            try {
                ImageIO.write(image, "png", new File(path));
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        }
    }



    // Запитує у користувача розміри сітки
    private void askGridDimensions() {
        JSpinner spinRows = new JSpinner(new SpinnerNumberModel(rows, 5, 100, 1));
        JSpinner spinCols = new JSpinner(new SpinnerNumberModel(cols, 5, 200, 1));

        JPanel panel = new JPanel(new GridLayout(2, 2, 5, 8));
        panel.add(new JLabel("Рядки (висота):"));
        panel.add(spinRows);
        panel.add(new JLabel("Стовпці (ширина):"));
        panel.add(spinCols);

        int result = JOptionPane.showConfirmDialog(
                null, panel, "Розміри сітки вишивки", JOptionPane.OK_CANCEL_OPTION);

        if (result == JOptionPane.OK_OPTION) {
            rows = (Integer) spinRows.getValue();
            cols = (Integer) spinCols.getValue();
        }
    }




    // Завантажує візерунок з іменем
    private void loadNamePatternIntoGrid() {
        String[] namePattern = {
                "                        X   ",
                " XX  X  X  XX  XXX   X  X  X",
                "X  X X  X  X X X  X  X  X XX",
                "XXXX XXXX  X X XXX   X  XX X",
                "X  X X  X XXXX X     X  X  X",
                "X  X X  X X  X X     X  X  X"
        };

        int patH = namePattern.length;
        int patW = namePattern[0].length();

        int startRow = Math.max(0, (rows - patH) / 2);
        int startCol = Math.max(0, (cols - patW) / 2);

        for (int r = 0; r < patH && (startRow + r) < rows; r++) {
            for (int c = 0; c < namePattern[r].length() && (startCol + c) < cols; c++) {
                if (namePattern[r].charAt(c) == 'X') {
                    grid[startRow + r][startCol + c] = Color.RED;
                }
            }
        }
    }




    // Завантажує візерунок з PNG файлу
    private void loadFromPNG() {
        JFileChooser fileChooser = new JFileChooser();
        if (fileChooser.showOpenDialog(null) == JFileChooser.APPROVE_OPTION) {
            File file = fileChooser.getSelectedFile();
            try {
                BufferedImage image = ImageIO.read(file);
                if (image == null) {
                    JOptionPane.showMessageDialog(null, "Не вдалося відкрити файл.");
                    return;
                }

                int newRows = Math.min(image.getHeight(), 100);
                int newCols = Math.min(image.getWidth(), 200);

                if (newRows < 1 || newCols < 1) {
                    JOptionPane.showMessageDialog(null, "Файл порожній або пошкоджений.");
                    return;
                }

                rows = newRows;
                cols = newCols;
                grid = new Color[rows][cols];

                for (int r = 0; r < rows; r++) {
                    for (int c = 0; c < cols; c++) {
                        Color color = new Color(image.getRGB(c, r), true);
                        boolean isWhite = color.getRed() > 240
                                && color.getGreen() > 240
                                && color.getBlue() > 240;
                        grid[r][c] = (!isWhite && color.getAlpha() > 10) ? color : null;
                    }
                }

                renderCanvas();

            } catch (IOException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(null, "Помилка читання файлу: " + ex.getMessage());
            }
        }
    }




    // Малює напівпрозорий синій прямокутник для виділення фрагмента
    private void drawSelectionOverlay(int r1, int c1, int r2, int c2) {
        renderCanvas();

        int minR = Math.min(r1, r2), maxR = Math.max(r1, r2);
        int minC = Math.min(c1, c2), maxC = Math.max(c1, c2);

        int x = minC * CELL_SIZE;
        int y = minR * CELL_SIZE;
        int w = (maxC - minC + 1) * CELL_SIZE;
        int h = (maxR - minR + 1) * CELL_SIZE;

        selectionOverlay = new GRect(x, y, w, h);
        selectionOverlay.setColor(Color.BLUE);
        selectionOverlay.setFilled(true);
        selectionOverlay.setFillColor(new Color(0, 0, 255, 60));
        add(selectionOverlay);
    }




    // Дублює виділений фрагмент по всьому полотну з урахуванням симетрії
    private void duplicateFragment() {
        if (fragment == null || fragRows == 0 || fragCols == 0) {
            JOptionPane.showMessageDialog(null,
                    "Спочатку виділіть фрагмент кнопкою «Виділити фрагмент».");
            return;
        }

        grid = new Color[rows][cols];

        for (int tileR = 0; tileR * fragRows < rows; tileR++) {
            for (int tileC = 0; tileC * fragCols < cols; tileC++) {

                for (int fr = 0; fr < fragRows; fr++) {
                    for (int fc = 0; fc < fragCols; fc++) {

                        int destR = tileR * fragRows + fr;
                        int destC = tileC * fragCols + fc;
                        if (destR >= rows || destC >= cols) continue;

                        int srcR = (symVertical   && tileR % 2 == 1) ? fragRows - 1 - fr : fr;
                        int srcC = (symHorizontal && tileC % 2 == 1) ? fragCols - 1 - fc : fc;

                        grid[destR][destC] = fragment[srcR][srcC];
                    }
                }
            }
        }

        renderCanvas();
    }

}