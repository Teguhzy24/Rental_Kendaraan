package id.lancarjaya.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import id.lancarjaya.model.Kategori;

public interface LaporanDao {

    record BarisPendapatan(int bookingId, LocalDate tanggalLunas, String pelanggan, String motor,
                           BigDecimal sewa, BigDecimal denda) {
        public BigDecimal jumlah() {
            return sewa.add(denda);
        }
    }

    /** Masa sewa satu unit; kembali null bila motor belum dikembalikan. */
    record MasaSewa(int motorId, String motor, LocalDate serah, LocalDate kembali) {
    }

    /** kategori null = semua. */
    List<BarisPendapatan> pendapatan(Connection c, LocalDate awal, LocalDate akhir, Kategori kategori)
            throws SQLException;

    /** Semua unit (termasuk yang tanpa sewa: serah dan kembali null). */
    List<MasaSewa> masaSewa(Connection c, LocalDate awal, LocalDate akhir, Kategori kategori)
            throws SQLException;
}
