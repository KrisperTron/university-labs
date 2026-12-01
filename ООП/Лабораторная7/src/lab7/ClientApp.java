package lab7;

import javax.swing.*;
import java.awt.*;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;
import java.net.Socket;

public class ClientApp {
    private static final int PORT = 8081;

    private final JPanel matrixGrid = new JPanel();
    private volatile Matrix matrix;

    public static void main(String[] args) {
        // Java 8: лямбда-выражение и ссылка на метод
        SwingUtilities.invokeLater(() -> new ClientApp().start());
    }

    private void start() {
        JFrame frame = new JFrame("Лабораторная 7");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(750, 500);
        frame.setMinimumSize(new Dimension(650, 400));

        JTextField rowsField = new JTextField("5", 5);
        JTextField colsField = new JTextField("5", 5);

        JButton generateBtn = new JButton("Показать матрицу");
        JButton calculateBtn = new JButton("Рассчитать сумму нечётных элементов");
        JLabel sumLabel = new JLabel("Сумма нечётных элементов: ");

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topPanel.add(new JLabel("Строк:"));
        topPanel.add(rowsField);
        topPanel.add(new JLabel("Столбцов:"));
        topPanel.add(colsField);
        topPanel.add(generateBtn);

        JPanel calculatePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        calculatePanel.add(calculateBtn);
        calculatePanel.add(sumLabel);

        JPanel topBox = new JPanel();
        topBox.setLayout(new BoxLayout(topBox, BoxLayout.Y_AXIS));
        topBox.add(topPanel);
        topBox.add(calculatePanel);

        JPanel centerWrapper = new JPanel(new GridBagLayout());
        centerWrapper.add(matrixGrid);
        JScrollPane scrollPane = new JScrollPane(centerWrapper);

        generateBtn.addActionListener(e -> {
            Integer rows = parseSize(frame, rowsField.getText(), "Строк");
            if (rows == null)
                return;
            Integer cols = parseSize(frame, colsField.getText(), "Столбцов");
            if (cols == null)
                return;

            matrix = new Matrix(rows, cols);
            displayMatrix(matrix);
            sumLabel.setText("Сумма нечётных элементов: ");
        });

        calculateBtn.addActionListener(e -> {
            Integer rows = parseSize(frame, rowsField.getText(), "Строк");
            if (rows == null)
                return;
            Integer cols = parseSize(frame, colsField.getText(), "Столбцов");
            if (cols == null)
                return;

            if (matrix == null || matrix.getRows() != rows || matrix.getColumns() != cols) {
                matrix = new Matrix(rows, cols);
                displayMatrix(matrix);
            }

            generateBtn.setEnabled(false);
            calculateBtn.setEnabled(false);

            new Thread(() -> {
                // Java 7: try-with-resources и подчёркивание в числовом литерале
                try (Socket socket = new Socket("localhost", PORT);
                        ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                        DataInputStream in = new DataInputStream(socket.getInputStream())) {

                    socket.setSoTimeout(5_000);
                    out.writeObject(matrix);
                    out.flush();
                    double sum = in.readDouble();

                    SwingUtilities
                            .invokeLater(() -> sumLabel.setText(String.format("Сумма нечётных элементов: %.2f", sum)));
                } catch (IOException ex) {
                    SwingUtilities
                            .invokeLater(() -> sumLabel.setText("Сумма нечётных элементов: ошибка связи с сервером"));
                } finally {
                    SwingUtilities.invokeLater(() -> {
                        generateBtn.setEnabled(true);
                        calculateBtn.setEnabled(true);
                    });
                }
            }).start();
        });

        frame.setLayout(new BorderLayout());
        frame.add(topBox, BorderLayout.NORTH);
        frame.add(scrollPane, BorderLayout.CENTER);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        generateBtn.doClick();
    }

    private void displayMatrix(Matrix m) {
        matrixGrid.removeAll();
        if (m != null) {
            matrixGrid.setLayout(new GridLayout(m.getRows(), m.getColumns(), 4, 4));
            for (int r = 0; r < m.getRows(); r++) {
                for (int c = 0; c < m.getColumns(); c++) {
                    JLabel cell = new JLabel(String.format("%.2f", m.getElement(r, c)), SwingConstants.CENTER);
                    cell.setPreferredSize(new Dimension(65, 30));
                    cell.setOpaque(true);
                    cell.setBackground(new Color(250, 250, 250));
                    cell.setBorder(BorderFactory.createLineBorder(new Color(176, 176, 176)));
                    matrixGrid.add(cell);
                }
            }
        }
        matrixGrid.revalidate();
        matrixGrid.repaint();
    }

    private Integer parseSize(Component parent, String rawText, String fieldName) {
        String text = rawText.trim();
        if (text.isEmpty()) {
            showError(parent, "Поле «" + fieldName + "» не должно быть пустым!");
            return null;
        }
        if (text.chars().anyMatch(Character::isLetter)) {
            showError(parent, "В поле «" + fieldName + "» введены буквы!");
            return null;
        }
        if (text.contains(".") || text.contains(",")) {
            showError(parent, "В поле «" + fieldName + "» введено нецелое число!");
            return null;
        }
        try {
            int val = Integer.parseInt(text);
            if (val < 0) {
                showError(parent, "В поле «" + fieldName + "» введено отрицательное число!");
                return null;
            }
            if (val == 0) {
                showError(parent, "Размер в поле «" + fieldName + "» должен быть больше нуля!");
                return null;
            }
            if (val > 100) {
                showError(parent, "Слишком большой размер в поле «" + fieldName + "» (максимум 100)!");
                return null;
            }
            return val;
        } catch (NumberFormatException e) {
            showError(parent, "Некорректное число в поле «" + fieldName + "»!");
            return null;
        }
    }

    private void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
    }
}
