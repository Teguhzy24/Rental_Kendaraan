package id.lancarjaya.model;

import java.time.LocalDateTime;

public record SerahTerima(int bookingId, int penggunaId, LocalDateTime waktu, int kmAwal,
        String kondisi, String kelengkapan) {

}
