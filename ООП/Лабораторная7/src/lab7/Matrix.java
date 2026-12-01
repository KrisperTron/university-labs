package lab7;

import java.io.Serializable;
import java.util.Arrays;
import java.util.concurrent.ThreadLocalRandom;

public class Matrix implements Serializable {
    private static final long serialVersionUID = 1L;

    private final double[][] matrix;

    public Matrix(int rows, int columns) {
        if (rows < 1 || columns < 1) {
            throw new IllegalArgumentException("Размеры матрицы должны быть положительными");
        }
        matrix = new double[rows][columns];

        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < columns; j++) {
                matrix[i][j] = random.nextDouble(-100, 100);
            }
        }
    }

    public int getRows() {
        return matrix.length;
    }

    public int getColumns() {
        return matrix[0].length;
    }

    public double getElement(int row, int column) {
        return matrix[row][column];
    }

    public void setElement(int row, int column, double value) {
        matrix[row][column] = value;
    }

    public static double getOddSum(Matrix matrix) {
        if (matrix == null) {
            throw new IllegalArgumentException("Матрица не может быть null");
        }
        // Java 8: Stream API и лямбда-выражение
        return Arrays.stream(matrix.matrix)
                .flatMapToDouble(Arrays::stream)
                .filter(val -> Double.isFinite(val) && (long) val % 2 != 0)
                .sum();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (double[] row : matrix) {
            sb.append("( ");
            for (double val : row) {
                sb.append(String.format("%.2f ", val));
            }
            sb.append(")\n");
        }
        return sb.toString();
    }
}
