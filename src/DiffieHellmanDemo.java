import java.util.Scanner;

public class DiffieHellmanDemo {

    // Метод для швидкого піднесення до степеня за модулем (алгоритм "square-and-multiply")
    public static long modPow(long base, long exp, long mod) {
        long result = 1;
        base = base % mod;

        while (exp > 0) {
            // Якщо exp непарне, домножуємо result на base
            if ((exp & 1) == 1) {
                result = (result * base) % mod;
            }
            // Підносимо base до квадрату по модулю mod
            base = (base * base) % mod;
            // Ділимо показник степеня на 2 (зсув вправо)
            exp >>= 1;
        }

        return result;
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("=== Алгоритм обміну ключами Діффі–Хеллмана ===");

        // Введення загальних параметрів q та a
        System.out.print("Введіть просте число q: ");
        long q = scanner.nextLong();

        System.out.print("Введіть примітивний корінь a (генератор): ");
        long a = scanner.nextLong();

        // приватні ключі сторін A і B
        System.out.print("Введіть секретний ключ користувача A (Xa): ");
        long xA = scanner.nextLong();

        System.out.print("Введіть секретний ключ користувача B (Xb): ");
        long xB = scanner.nextLong();

        // Обчислення відкритих ключів
        long yA = modPow(a, xA, q); // Y_A = a^Xa mod q
        long yB = modPow(a, xB, q); // Y_B = a^Xb mod q

        System.out.println("\nВідкритий ключ користувача A (Ya) = " + yA);
        System.out.println("Відкритий ключ користувача B (Yb) = " + yB);

        // Обчислення спільних секретних ключів
        long kA = modPow(yB, xA, q); // K_A = (Y_B)^Xa mod q
        long kB = modPow(yA, xB, q); // K_B = (Y_A)^Xb mod q

        System.out.println("\nОбчислений спільний ключ у A (K_A) = " + kA);
        System.out.println("Обчислений спільний ключ у B (K_B) = " + kB);

        // Перевірка, що ключі співпали
        if (kA == kB) {
            System.out.println("\nУСПІХ: спільний секретний ключ співпадає.");
        } else {
            System.out.println("\nПОМИЛКА: ключі не співпадають, перевірте вихідні дані.");
        }
    }
}
