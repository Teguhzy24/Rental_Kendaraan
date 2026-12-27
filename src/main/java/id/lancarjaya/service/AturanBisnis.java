package id.lancarjaya.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Perhitungan murni AB-01, AB-02, dan AB-03. Tidak menyentuh basis data
 * sehingga mudah diuji.
 */
public final class AturanBisnis {

    private static final long MENIT_PER_HARI = 24 * 60;
    private static final long TOLERANSI_MENIT = 60;

    private AturanBisnis() {
    }

    /**
     * AB-01. Jadwal yang hanya bersentuhan di ujung bukan bentrok.
     */
    public static boolean bentrok(LocalDateTime mulaiBaru, LocalDateTime selesaiBaru,
            LocalDateTime mulaiLama, LocalDateTime selesaiLama) {
        return mulaiBaru.isBefore(selesaiLama) && selesaiBaru.isAfter(mulaiLama);
    }

    /**
     * AB-02. Dibulatkan ke atas per 24 jam, minimal 1 hari.
     */
    public static int hariSewa(LocalDateTime mulai, LocalDateTime selesai) {
        if (!selesai.isAfter(mulai)) {
            throw new AturanException("Waktu selesai harus setelah waktu mulai.");
        }
        long menit = Duration.between(mulai, selesai).toMinutes();
        return (int) Math.max(1, (menit + MENIT_PER_HARI - 1) / MENIT_PER_HARI);
    }

    public static long menitTelat(LocalDateTime jadwalKembali, LocalDateTime waktuKembali) {
        return Math.max(0, Duration.between(jadwalKembali, waktuKembali).toMinutes());
    }

    /**
     * AB-03. Toleransi 60 menit (sekali). Tiap blok 24 jam penuh = 100% tarif
     * harian; sisanya 10% per jam (dibulatkan ke atas), maksimal 100%.
     */
    public static BigDecimal dendaTelat(BigDecimal tarifHarian, long menitTelat) {
        if (menitTelat <= TOLERANSI_MENIT) {
            return BigDecimal.ZERO;
        }
        long blok = menitTelat / MENIT_PER_HARI;
        long jamSisa = (menitTelat % MENIT_PER_HARI + 59) / 60;
        long persen = blok * 100 + Math.min(100, jamSisa * 10);
        return tarifHarian.multiply(BigDecimal.valueOf(persen))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
    }
}
