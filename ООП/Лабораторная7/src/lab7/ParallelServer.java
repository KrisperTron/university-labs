package lab7;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ParallelServer {
    public static final int PORT = 7777;

    public static void main(String[] args) {
        ExecutorService pool = Executors.newFixedThreadPool(Runtime.getRuntime().availableProcessors());

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("Параллельный сервер запущен на порту " + PORT);
            while (!serverSocket.isClosed()) {
                Socket client = serverSocket.accept();
                // Java 8: лямбда-выражение для параллельной обработки запроса
                pool.execute(() -> handleClient(client));
            }
        } catch (IOException e) {
            e.printStackTrace();
        } finally {
            pool.shutdown();
        }
    }

    private static void handleClient(Socket clientSocket) {
        try (Socket socket = clientSocket) {
            socket.setSoTimeout(5_000);
            try (ObjectInputStream inStream = new ObjectInputStream(socket.getInputStream());
                 DataOutputStream outStream = new DataOutputStream(socket.getOutputStream())) {

                Object obj = inStream.readObject();
                if (obj instanceof Matrix) {
                    Matrix matrix = (Matrix) obj;
                    double sum = Matrix.getOddSum(matrix);
                    outStream.writeDouble(sum);
                    outStream.flush();
                    System.out.printf("[%s] Обработана матрица %dx%d, сумма: %.2f%n",
                            Thread.currentThread().getName(), matrix.getRows(), matrix.getColumns(), sum);
                }
            }
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Ошибка клиента: " + e.getMessage());
        }
    }
}
