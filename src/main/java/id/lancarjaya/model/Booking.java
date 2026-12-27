package id.lancarjaya.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Transaksi utama. namaPelanggan dan pelat hanya dipakai untuk tampilan.
 */
public record Booking(int id, int pelangganId, int motorId, int penggunaId,
        LocalDateTime mulai, LocalDateTime selesai, int hari,
        BigDecimal tarifHarian, BigDecimal diskon, BigDecimal total,
        StatusBooking status, String namaPelanggan, String pelat) {

    public String nomor() {
        return String.format("BK-%05d", id);
    }
}
