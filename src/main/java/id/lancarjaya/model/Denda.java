package id.lancarjaya.model;

import java.math.BigDecimal;

/** jenis: TELAT atau KERUSAKAN. */
public record Denda(String jenis, BigDecimal jumlah, String keterangan) {
}
