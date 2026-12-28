package id.lancarjaya.util;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import id.lancarjaya.service.AturanException;

public final class Format {

    private static final DateTimeFormatter TANGGAL = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter WAKTU = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    private Format() {
    }

    public static String rupiah(BigDecimal nilai) {
        DecimalFormatSymbols s = new DecimalFormatSymbols(Locale.ROOT);
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        return "Rp " + new DecimalFormat("#,##0", s).format(nilai);
    }

    public static String tanggal(LocalDate t) {
        return TANGGAL.format(t);
    }

    public static String waktu(LocalDateTime t) {
        return WAKTU.format(t);
    }

    /** Menerima "100000", "100.000", atau "Rp 100.000". Nol boleh; aturan "> 0" diperiksa pemanggil. */
    public static BigDecimal uang(String teks, String namaField) {
        String t = teks == null ? "" : teks.trim().replaceFirst("(?i)^rp\\s*", "");
        if (t.isEmpty()) {
            throw new AturanException(namaField + " wajib diisi.");
        }
        if (!t.matches("\\d{1,3}(\\.\\d{3})+|\\d+") || t.replace(".", "").length() > 12) {
            throw new AturanException(namaField
                    + " harus berupa angka rupiah tanpa tanda minus atau desimal, contoh 100000.");
        }
        return new BigDecimal(t.replace(".", ""));
    }

    /** Bilangan bulat tidak negatif, untuk kilometer. */
    public static int bulat(String teks, String namaField) {
        String t = teks == null ? "" : teks.trim();
        if (t.isEmpty()) {
            throw new AturanException(namaField + " wajib diisi.");
        }
        if (!t.matches("\\d{1,7}")) {
            throw new AturanException(namaField + " harus berupa angka bulat 0 sampai 9999999.");
        }
        return Integer.parseInt(t);
    }
}
