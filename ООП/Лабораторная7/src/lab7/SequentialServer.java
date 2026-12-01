package lab7;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class SequentialServer {
    public static final int PORT = 8081;

    public static void main(String[] args) {
        System.out.println("Последовательный сервер запущен на порту " + PORT);
        
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (!serverSocket.isClosed()) {
                try (Socket client = serverSocket.accept()) {
                    client.setSoTimeout(5_000);
                    try (ObjectInputStream inStream = new ObjectInputStream(client.getInputStream());
                         DataOutputStream outStream = new DataOutputStream(client.getOutputStream())) {

                        Object obj = inStream.readObject();
                        if (obj instanceof Matrix) {
                            Matrix matrix = (Matrix) obj;
                            double sum = Matrix.getOddSum(matrix);
                            outStream.writeDouble(sum);
                            outStream.flush();
                            System.out.printf("Обработана матрица %dx%d, сумма: %.2f%n",
                                    matrix.getRows(), matrix.getColumns(), sum);
                        }
                    }
                } catch (IOException | ClassNotFoundException e) {
                    System.err.println("Ошибка клиента: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
