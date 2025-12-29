import java.nio.charset.StandardCharsets;
public class DiffieHellmanUtil {

    // Швидке піднесення до степеня за модулем
    public static long modPow(long base, long exp, long mod) {
        long result = 1;
        base = base % mod;

        while (exp > 0) {
            if ((exp & 1) == 1) {
                result = (result * base) % mod;
            }
            base = (base * base) % mod;
            exp >>= 1;
        }

        return result;
    }

    // Перетворення байтів у hex-рядок
    public static String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    // Перетворення hex-рядка у байти
    public static byte[] hexToBytes(String hex) {
        int len = hex.length();
        byte[] data = new byte[len / 2];

        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(hex.charAt(i), 16) << 4)
                    + Character.digit(hex.charAt(i + 1), 16));
        }
        return data;
    }

    // Шифрування (XOR одним байтом ключа)
    public static String encrypt(String plainText, int keyByte) {
        byte[] bytes = plainText.getBytes(StandardCharsets.UTF_8);
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) (bytes[i] ^ keyByte);
        }
        return bytesToHex(bytes);
    }

    // Розшифрування (XOR тим же байтом)
    public static String decrypt(String hexCipherText, int keyByte) {
        byte[] bytes = hexToBytes(hexCipherText);
        for (int i = 0; i < bytes.length; i++) {
            bytes[i] = (byte) (bytes[i] ^ keyByte);
        }
        return new String(bytes, StandardCharsets.UTF_8);
    }
}

