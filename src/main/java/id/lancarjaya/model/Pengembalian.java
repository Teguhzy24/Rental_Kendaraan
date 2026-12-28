package id.lancarjaya.model;

import java.time.LocalDateTime;

public record Pengembalian(int id, int bookingId, int penggunaId, LocalDateTime waktu,
                           int kmAkhir, boolean rusak) {
}
