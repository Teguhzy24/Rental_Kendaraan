package id.lancarjaya.dao.impl;

import id.lancarjaya.dao.BookingDao;
import id.lancarjaya.model.Booking;
import id.lancarjaya.model.StatusBooking;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class BookingDaoImpl implements BookingDao {

    private static final String PILIH = "SELECT b.*, p.nama AS nama_pelanggan, m.pelat FROM booking b "
            + "JOIN pelanggan p ON p.id = b.pelanggan_id JOIN motor m ON m.id = b.motor_id ";

    private static Booking petakan(ResultSet r) throws SQLException {
        return new Booking(r.getInt("id"), r.getInt("pelanggan_id"), r.getInt("motor_id"),
                r.getInt("pengguna_id"), Sql.waktu(r, "mulai"), Sql.waktu(r, "selesai"),
                r.getInt("hari"), r.getBigDecimal("tarif_harian"), r.getBigDecimal("diskon"),
                r.getBigDecimal("total"), StatusBooking.valueOf(r.getString("status")),
                r.getString("nama_pelanggan"), r.getString("pelat"));
    }

    @Override
    public List<Booking> cari(Connection c, String nama, String pelat, StatusBooking status,
            LocalDate dari, LocalDate sampai) throws SQLException {
        String st = status == null ? "" : status.name();
        LocalDateTime awal = dari == null ? null : dari.atStartOfDay();
        LocalDateTime akhir = sampai == null ? null : sampai.plusDays(1).atStartOfDay();
        return Sql.daftar(c, PILIH + "WHERE p.nama LIKE ? AND m.pelat LIKE ? "
                + "AND (? = '' OR b.status = ?) "
                + "AND (? IS NULL OR b.selesai > ?) AND (? IS NULL OR b.mulai < ?) "
                + "ORDER BY b.mulai DESC, b.id DESC",
                BookingDaoImpl::petakan, Sql.mengandung(nama), Sql.mengandung(pelat), st, st,
                awal, awal, akhir, akhir);
    }

    @Override
    public Booking ambil(Connection c, int id) throws SQLException {
        return Sql.satu(c, PILIH + "WHERE b.id = ?", BookingDaoImpl::petakan, id);
    }

    @Override
    public Booking kunci(Connection c, int id) throws SQLException {
        Sql.satu(c, "SELECT id FROM booking WHERE id = ? FOR UPDATE", r -> r.getInt(1), id);
        return ambil(c, id);
    }

    @Override
    public List<Booking> bentrok(Connection c, int motorId, LocalDateTime mulai, LocalDateTime selesai,
            int idKecuali) throws SQLException {
        return Sql.daftar(c, PILIH + "WHERE b.motor_id = ? AND b.id <> ? "
                + "AND b.status IN ('DIPESAN','BERJALAN') AND ? < b.selesai AND ? > b.mulai "
                + "ORDER BY b.mulai",
                BookingDaoImpl::petakan, motorId, idKecuali, mulai, selesai);
    }

    @Override
    public Booking berikutnyaSebelum(Connection c, int motorId, LocalDateTime batas, int idKecuali)
            throws SQLException {
        return Sql.satu(c, PILIH + "WHERE b.motor_id = ? AND b.id <> ? AND b.status = 'DIPESAN' "
                + "AND b.mulai < ? ORDER BY b.mulai LIMIT 1",
                BookingDaoImpl::petakan, motorId, idKecuali, batas);
    }

    @Override
    public int tambah(Connection c, Booking b) throws SQLException {
        return Sql.tambah(c, "INSERT INTO booking (pelanggan_id, motor_id, pengguna_id, mulai, selesai, "
                + "hari, tarif_harian, diskon, total, status) VALUES (?,?,?,?,?,?,?,?,?,?)",
                b.pelangganId(), b.motorId(), b.penggunaId(), b.mulai(), b.selesai(), b.hari(),
                b.tarifHarian(), b.diskon(), b.total(), b.status());
    }

    @Override
    public void gantiUnit(Connection c, Booking b) throws SQLException {
        Sql.jalankan(c, "UPDATE booking SET motor_id=?, tarif_harian=?, diskon=?, total=? WHERE id=?",
                b.motorId(), b.tarifHarian(), b.diskon(), b.total(), b.id());
    }

    @Override
    public void setStatus(Connection c, int id, StatusBooking status) throws SQLException {
        Sql.jalankan(c, "UPDATE booking SET status=? WHERE id=?", status, id);
    }
}
