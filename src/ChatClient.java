import java.io.*;
import java.net.Socket;
import java.util.Random;
import java.util.Scanner;

public class ChatClient {

    private static final String HOST = "localhost";
    private static final int PORT = 5000;

    private BufferedReader in;
    private PrintWriter out;
    private int keyByte; // байт ключа для XOR
    private String name;

    public static void main(String[] args) {
        new ChatClient().startClient();
    }

    public void startClient() {
        try (Socket socket = new Socket(HOST, PORT)) {
            System.out.println("Підключено до сервера " + HOST + ":" + PORT);

            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            out = new PrintWriter(socket.getOutputStream(), true);

            // Діффі-Хеллман обмін
            performDiffieHellmanHandshake();

            // Введення імені користувача
            Scanner scanner = new Scanner(System.in);
            System.out.print("Введіть ваше ім'я: ");
            name = scanner.nextLine().trim();
            out.println("NAME:" + name);

            // Потік, який слухає сервер і виводить повідомлення
            Thread readerThread = new Thread(this::readMessagesLoop);
            readerThread.setDaemon(true);
            readerThread.start();

            System.out.println("Тепер можна писати повідомлення. Для виходу – просто закрийте вікно або натисніть Ctrl+C.");
            // Основний цикл відправки повідомлень
            while (true) {
                String text = scanner.nextLine();
                if (text == null) break;
                if (text.trim().isEmpty()) continue;

                String hex = DiffieHellmanUtil.encrypt(text, keyByte);
                out.println("MSG:" + hex);
            }

        } catch (IOException e) {
            System.out.println("З'єднання з сервером розірвано.");
        }
    }

    private void performDiffieHellmanHandshake() throws IOException {
        // Читаємо параметри від сервера
        long q = 0;
        long a = 0;
        long yServer = 0;

        String line;

        // Q
        line = in.readLine();
        if (line != null && line.startsWith("Q:")) {
            q = Long.parseLong(line.substring("Q:".length()).trim());
        }

        // A
        line = in.readLine();
        if (line != null && line.startsWith("A:")) {
            a = Long.parseLong(line.substring("A:".length()).trim());
        }

        // Y_SERVER
        line = in.readLine();
        if (line != null && line.startsWith("Y_SERVER:")) {
            yServer = Long.parseLong(line.substring("Y_SERVER:".length()).trim());
        }

        System.out.println("Отримано параметри Діффі-Хеллмана від сервера:");
        System.out.println("q = " + q + ", a = " + a + ", Y_SERVER = " + yServer);

        // Генеруємо приватний ключ клієнта
        Random random = new Random();
        long xClient = 1 + random.nextInt((int) (q - 2));
        long yClient = DiffieHellmanUtil.modPow(a, xClient, q);

        // Надсилаємо свій відкритий ключ
        out.println("Y_CLIENT:" + yClient);

        // Обчислюємо спільний ключ
        long sharedKey = DiffieHellmanUtil.modPow(yServer, xClient, q);
        keyByte = (int) (sharedKey % 256);
        if (keyByte == 0) keyByte = 1;

        System.out.println("Спільний секретний ключ = " + sharedKey + " (keyByte = " + keyByte + ")");

        // Чекаємо підтвердження
        line = in.readLine();
        if (line == null || !line.startsWith("HANDSHAKE_OK")) {
            throw new IOException("Не вдалося завершити обмін ключами з сервером");
        }

        System.out.println("Обмін ключами успішно завершено.");
    }

    private void readMessagesLoop() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith("MSG:")) {
                    String hex = line.substring("MSG:".length());
                    String plain = DiffieHellmanUtil.decrypt(hex, keyByte);
                    System.out.println(plain);
                }
            }
        } catch (IOException e) {
            System.out.println("З'єднання з сервером розірвано (читання).");
        }
    }
}

