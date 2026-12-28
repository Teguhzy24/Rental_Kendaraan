package id.lancarjaya.dao;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import id.lancarjaya.model.Booking;
import id.lancarjaya.model.StatusBooking;

public interface BookingDao {
    /** status null = semua; dari/sampai null = tanpa batas. */
    List<Booking> cari(Connection c, String nama, String pelat, StatusBooking status,
                       LocalDate dari, LocalDate sampai) throws SQLException;
    Booking ambil(Connection c, int id) throws SQLException;
    Booking kunci(Connection c, int id) throws SQLException;
    /** Booking Dipesan/Berjalan yang tumpang tindih (AB-01), selain idKecuali. */
    List<Booking> bentrok(Connection c, int motorId, LocalDateTime mulai, LocalDateTime selesai,
                          int idKecuali) throws SQLException;
    /** Booking Dipesan paling awal pada unit yang jadwal mulainya sebelum batas. */
    Booking berikutnyaSebelum(Connection c, int motorId, LocalDateTime batas, int idKecuali)
            throws SQLException;
    int tambah(Connection c, Booking b) throws SQLException;
    void gantiUnit(Connection c, Booking b) throws SQLException;
    void setStatus(Connection c, int id, StatusBooking status) throws SQLException;
}
