import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ChatServer {

    // Порт, на якому слухає сервер
    private static final int PORT = 5000;

    // Параметри Діффі-Хеллмана (для спрощення – фіксовані)
    private static final long Q = 353;
    private static final long A = 3;

    // Приватний ключ сервера
    private static final long SERVER_PRIVATE;
    private static final long SERVER_PUBLIC;

    // Список підключених клієнтів
    private static final List<ClientHandler> clients = new ArrayList<>();

    static {
        // Генеруємо секрет сервера один раз
        Random random = new Random();
        SERVER_PRIVATE = 1 + random.nextInt((int) (Q - 2)); // [1; Q-1]
        SERVER_PUBLIC = DiffieHellmanUtil.modPow(A, SERVER_PRIVATE, Q);
        System.out.println("SERVER_PRIVATE = " + SERVER_PRIVATE);
        System.out.println("SERVER_PUBLIC (Y_SERVER) = " + SERVER_PUBLIC);
    }

    public static void main(String[] args) {
        System.out.println("=== ChatServer з Діффі-Хеллманом запущений на порту " + PORT + " ===");

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = serverSocket.accept();
                ClientHandler handler = new ClientHandler(socket);
                synchronized (clients) {
                    clients.add(handler);
                }
                handler.start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // Розсилка повідомлення всім клієнтам
    public static void broadcast(String fromName, String messagePlainText) {
        System.out.println("Від " + fromName + ": " + messagePlainText);
        synchronized (clients) {
            for (ClientHandler client : clients) {
                client.sendMessage(fromName, messagePlainText);
            }
        }
    }

    // Видалення клієнта при відключенні
    public static void removeClient(ClientHandler handler) {
        synchronized (clients) {
            clients.remove(handler);
        }
    }

    // Внутрішній клас обробки окремого клієнта
    private static class ClientHandler extends Thread {
        private final Socket socket;
        private BufferedReader in;
        private PrintWriter out;
        private String clientName = "Unknown";
        private int keyByte; // байт ключа для XOR

        public ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                out = new PrintWriter(socket.getOutputStream(), true);

                // Діффі-Хеллман обмін
                performDiffieHellmanHandshake();

                // Отримуємо ім'я від клієнта
                String line = in.readLine();
                if (line != null && line.startsWith("NAME:")) {
                    clientName = line.substring("NAME:".length()).trim();
                    System.out.println("Клієнт підключився: " + clientName);
                    broadcast("SERVER", clientName + " приєднався до чату.");
                }

                // Основний цикл читання повідомлень
                while ((line = in.readLine()) != null) {
                    if (line.startsWith("MSG:")) {
                        String hex = line.substring("MSG:".length());
                        String plain = DiffieHellmanUtil.decrypt(hex, keyByte);
                        // Розсилаємо повідомлення іншим
                        broadcast(clientName, plain);
                    }
                }
            } catch (IOException e) {
                System.out.println("Клієнт відключився: " + clientName);
            } finally {
                ChatServer.removeClient(this);
                broadcast("SERVER", clientName + " вийшов з чату.");
                try {
                    socket.close();
                } catch (IOException ignore) {
                }
            }
        }

        private void performDiffieHellmanHandshake() throws IOException {
            // Надсилаємо клієнту Q, A та відкритий ключ сервера
            out.println("Q:" + Q);
            out.println("A:" + A);
            out.println("Y_SERVER:" + SERVER_PUBLIC);

            // Чекаємо відкритий ключ клієнта
            String line = in.readLine();
            if (line == null || !line.startsWith("Y_CLIENT:")) {
                throw new IOException("Невірний протокол Діффі-Хеллмана від клієнта");
            }

            long yClient = Long.parseLong(line.substring("Y_CLIENT:".length()).trim());
            long sharedKey = DiffieHellmanUtil.modPow(yClient, SERVER_PRIVATE, Q);
            keyByte = (int) (sharedKey % 256);
            if (keyByte == 0) keyByte = 1;

            System.out.println("Створено спільний ключ для нового клієнта: " + sharedKey +
                    " (keyByte = " + keyByte + ")");

            out.println("HANDSHAKE_OK");
        }

        // Надсилання повідомлення одному клієнту
        public void sendMessage(String fromName, String messagePlainText) {
            if (out != null) {
                String full = fromName + ": " + messagePlainText;
                String hex = DiffieHellmanUtil.encrypt(full, keyByte);
                out.println("MSG:" + hex);
            }
        }
    }
}

