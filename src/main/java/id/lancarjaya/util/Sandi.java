package id.lancarjaya.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash kata sandi PBKDF2-HMAC-SHA256 bersalt. */
public final class Sandi {

    private static final int ITERASI = 120_000;

    private Sandi() {
    }

    public static String saltBaru() {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return HexFormat.of().formatHex(salt);
    }

    public static String hash(char[] sandi, String saltHex) {
        PBEKeySpec spec = new PBEKeySpec(sandi, HexFormat.of().parseHex(saltHex), ITERASI, 256);
        try {
            SecretKeyFactory f = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return HexFormat.of().formatHex(f.generateSecret(spec).getEncoded());
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        } finally {
            spec.clearPassword();
        }
    }

    public static boolean cocok(char[] sandi, String saltHex, String hashTersimpan) {
        return MessageDigest.isEqual(hash(sandi, saltHex).getBytes(), hashTersimpan.getBytes());
    }
}
