package id.lancarjaya.dao.impl;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import id.lancarjaya.dao.LaporanDao;
import id.lancarjaya.model.Kategori;

public class LaporanDaoImpl implements LaporanDao {

    @Override
    public List<BarisPendapatan> pendapatan(Connection c, LocalDate awal, LocalDate akhir,
                                            Kategori kategori) throws SQLException {
        String k = kategori == null ? "" : kategori.name();
        String sql = "SELECT b.id, bayar.lunas, p.nama AS pelanggan, "
                + "CONCAT(m.pelat, ' ', m.nama) AS motor, b.total, COALESCE(d.denda, 0) AS denda "
                + "FROM booking b "
                + "JOIN pelanggan p ON p.id = b.pelanggan_id "
                + "JOIN motor m ON m.id = b.motor_id "
                + "JOIN tipe_motor t ON t.id = m.tipe_id "
                + "JOIN (SELECT booking_id, MAX(waktu) AS lunas FROM pembayaran GROUP BY booking_id) bayar "
                + "  ON bayar.booking_id = b.id "
                + "LEFT JOIN (SELECT k.booking_id, SUM(x.jumlah) AS denda FROM pengembalian k "
                + "  JOIN denda x ON x.pengembalian_id = k.id GROUP BY k.booking_id) d "
                + "  ON d.booking_id = b.id "
                + "WHERE b.status = 'SELESAI' AND bayar.lunas >= ? AND bayar.lunas < ? "
                + "AND (? = '' OR t.kategori = ?) ORDER BY bayar.lunas, b.id";
        return Sql.daftar(c, sql,
                r -> new BarisPendapatan(r.getInt("id"), Sql.waktu(r, "lunas").toLocalDate(),
                        r.getString("pelanggan"), r.getString("motor"), r.getBigDecimal("total"),
                        r.getBigDecimal("denda")),
                awal.atStartOfDay(), akhir.plusDays(1).atStartOfDay(), k, k);
    }

    @Override
    public List<MasaSewa> masaSewa(Connection c, LocalDate awal, LocalDate akhir, Kategori kategori)
            throws SQLException {
        String k = kategori == null ? "" : kategori.name();
        // Unit nonaktif hanya ikut bila pernah disewa pada periode tersebut.
        String sql = "SELECT m.id, CONCAT(m.pelat, ' ', m.nama) AS motor, sewa.serah, sewa.kembali "
                + "FROM motor m JOIN tipe_motor t ON t.id = m.tipe_id "
                + "LEFT JOIN (SELECT b.motor_id, s.waktu AS serah, k.waktu AS kembali FROM booking b "
                + "  JOIN serah_terima s ON s.booking_id = b.id "
                + "  LEFT JOIN pengembalian k ON k.booking_id = b.id "
                + "  WHERE s.waktu < ? AND (k.waktu IS NULL OR k.waktu >= ?)) sewa "
                + "  ON sewa.motor_id = m.id "
                + "WHERE (? = '' OR t.kategori = ?) AND (m.aktif OR sewa.serah IS NOT NULL) "
                + "ORDER BY m.pelat, sewa.serah";
        return Sql.daftar(c, sql, r -> {
                    var serah = Sql.waktu(r, "serah");
                    var kembali = Sql.waktu(r, "kembali");
                    return new MasaSewa(r.getInt("id"), r.getString("motor"),
                            serah == null ? null : serah.toLocalDate(),
                            kembali == null ? null : kembali.toLocalDate());
                },
                akhir.plusDays(1).atStartOfDay(), awal.atStartOfDay(), k, k);
    }
}
