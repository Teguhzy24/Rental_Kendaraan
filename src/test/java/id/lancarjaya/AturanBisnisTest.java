package id.lancarjaya;

import id.lancarjaya.model.Kategori;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.model.TipeMotor;
import id.lancarjaya.service.AturanBisnis;
import id.lancarjaya.service.AturanException;
import id.lancarjaya.service.BookingService;
import id.lancarjaya.util.Format;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Contoh hitung PRD bagian 7. Tidak memerlukan basis data. */
class AturanBisnisTest {

    private static final BigDecimal TARIF = new BigDecimal("100000");
    private static final LocalDateTime MULAI = LocalDateTime.of(2027, 1, 4, 9, 0);

    private static Motor motor(Kategori k, int km, int kmServis) {
        TipeMotor t = new TipeMotor(1, "Uji", k, TARIF, k == Kategori.MATIC ? 3000 : 4000, true);
        return Motor.buat(1, t, "D 1 AB", "Uji", km, kmServis, StatusMotor.DISEWA, true);
    }

    private static long total(Kategori k, int jam) {
        return BookingService.hitung(motor(k, 0, 0), TARIF, MULAI, MULAI.plusHours(jam)).total().longValueExact();
    }

    private static long denda(long menit) {
        return AturanBisnis.dendaTelat(TARIF, menit).longValueExact();
    }

    @Test
    void hariSewa() {
        assertEquals(1, AturanBisnis.hariSewa(MULAI, MULAI.plusHours(1)));
        assertEquals(1, AturanBisnis.hariSewa(MULAI, MULAI.plusHours(24)));
        assertEquals(2, AturanBisnis.hariSewa(MULAI, MULAI.plusHours(24).plusMinutes(1)));
        assertThrows(AturanException.class, () -> AturanBisnis.hariSewa(MULAI, MULAI));
    }

    @Test
    void diskonMengikutiJenisMotor() {
        assertEquals(285_000, total(Kategori.MATIC, 72));
        assertEquals(270_000, total(Kategori.MANUAL, 72));
        assertEquals(200_000, total(Kategori.MANUAL, 48));
    }

    @Test
    void dendaTelat() {
        assertEquals(0, denda(60));
        assertEquals(20_000, denda(61));
        assertEquals(100_000, denda(10 * 60));
        assertEquals(100_000, denda(23 * 60));
        assertEquals(120_000, denda(26 * 60));
        assertEquals(200_000, denda(48 * 60));
    }

    @Test
    void batasServis() {
        Motor matic = motor(Kategori.MATIC, 1000, 1000);
        matic.kembalikan(1000 + 2999, false);
        assertEquals(StatusMotor.TERSEDIA, matic.getStatus());
        Motor matic2 = motor(Kategori.MATIC, 1000, 1000);
        matic2.kembalikan(1000 + 3000, false);
        assertEquals(StatusMotor.PERLU_SERVIS, matic2.getStatus());
        assertFalse(motor(Kategori.MANUAL, 0, 0).wajibServis(3999));
        assertTrue(motor(Kategori.MANUAL, 0, 0).wajibServis(4000));
        Motor rusak = motor(Kategori.MANUAL, 100, 100);
        rusak.kembalikan(101, true);
        assertEquals(StatusMotor.PERLU_SERVIS, rusak.getStatus());
    }

    @Test
    void jadwalBersentuhanBukanBentrok() {
        LocalDateTime akhir = MULAI.plusDays(1);
        assertFalse(AturanBisnis.bentrok(akhir, akhir.plusDays(1), MULAI, akhir));
        assertTrue(AturanBisnis.bentrok(akhir.minusMinutes(1), akhir.plusDays(1), MULAI, akhir));
    }

    @Test
    void isianUang() {
        assertEquals(new BigDecimal("100000"), Format.uang("Rp 100.000", "Tarif"));
        for (String salah : new String[]{"abc", "-1", "10,5", ""}) {
            assertThrows(AturanException.class, () -> Format.uang(salah, "Tarif"), salah);
        }
    }
}
