package id.lancarjaya.model;

import java.math.BigDecimal;
import java.time.LocalDate;

public record Perawatan(int id, int motorId, int penggunaId, LocalDate tanggalMulai,
                        LocalDate tanggalSelesai, String jenis, BigDecimal biaya,
                        String catatan, StatusPerawatan status, String pelat) {
}
