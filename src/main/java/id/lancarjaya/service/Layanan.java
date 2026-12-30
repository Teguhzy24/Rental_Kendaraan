package id.lancarjaya.service;

import java.time.Clock;

import id.lancarjaya.config.Database;
import id.lancarjaya.dao.BookingDao;
import id.lancarjaya.dao.MotorDao;
import id.lancarjaya.dao.PelangganDao;
import id.lancarjaya.dao.PengembalianDao;
import id.lancarjaya.dao.PerawatanDao;
import id.lancarjaya.dao.SerahTerimaDao;
import id.lancarjaya.dao.impl.BookingDaoImpl;
import id.lancarjaya.dao.impl.LaporanDaoImpl;
import id.lancarjaya.dao.impl.MotorDaoImpl;
import id.lancarjaya.dao.impl.PelangganDaoImpl;
import id.lancarjaya.dao.impl.PengembalianDaoImpl;
import id.lancarjaya.dao.impl.PenggunaDaoImpl;
import id.lancarjaya.dao.impl.PerawatanDaoImpl;
import id.lancarjaya.dao.impl.SerahTerimaDaoImpl;
import id.lancarjaya.dao.impl.TipeMotorDaoImpl;

/**
 * Merakit DAO dan service. Satu-satunya tempat kelas ...DaoImpl dibuat.
 */
public class Layanan {

    public final AuthService auth;
    public final PelangganService pelanggan;
    public final ArmadaService armada;
    public final BookingService booking;
    public final SerahTerimaService serahTerima;
    public final PengembalianService pengembalian;
    public final PerawatanService perawatan;
    public final LaporanService laporan;

    public Layanan(Database db, Clock jam) {
        BookingDao bookingDao = new BookingDaoImpl();
        MotorDao motorDao = new MotorDaoImpl();
        PelangganDao pelangganDao = new PelangganDaoImpl();
        PerawatanDao perawatanDao = new PerawatanDaoImpl();
        SerahTerimaDao serahDao = new SerahTerimaDaoImpl();
        PengembalianDao kembaliDao = new PengembalianDaoImpl();

        auth = new AuthService(db, new PenggunaDaoImpl());
        pelanggan = new PelangganService(db, pelangganDao);
        armada = new ArmadaService(db, new TipeMotorDaoImpl(), motorDao);
        booking = new BookingService(db, bookingDao, motorDao, pelangganDao, perawatanDao, jam);
        serahTerima = new SerahTerimaService(db, bookingDao, motorDao, serahDao, booking, jam);
        pengembalian = new PengembalianService(db, bookingDao, motorDao, serahDao, kembaliDao, jam);
        perawatan = new PerawatanService(db, perawatanDao, motorDao, bookingDao, jam);
        laporan = new LaporanService(db, new LaporanDaoImpl(), jam);
    }
}
