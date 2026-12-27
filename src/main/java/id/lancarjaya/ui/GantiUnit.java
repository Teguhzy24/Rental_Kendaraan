package id.lancarjaya.ui;

import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Motor;
import id.lancarjaya.service.Layanan;

import javax.swing.*;

/**
 * Dialog ganti unit dan pembatalan booking; dipakai di Booking dan Serah
 * Terima.
 */
final class GantiUnit {

    private GantiUnit() {
    }

    static void ganti(JComponent induk, Layanan layanan, Booking b, Runnable sesudah) {
        Tugas.jalankan(induk, null,
                () -> layanan.armada.cariMotor("", null, b.mulai(), b.selesai(), true), daftar -> {
                    var pilihan = daftar.stream().filter(m -> m.getId() != b.motorId()).toArray(Motor[]::new);
                    if (pilihan.length == 0) {
                        Ui.gagal(induk, "Tidak ada unit lain yang tersedia pada jadwal ini.");
                        return;
                    }
                    Object m = JOptionPane.showInputDialog(induk,
                            "Unit pengganti untuk " + b.nomor() + " (tipe berbeda: tarif dihitung ulang):",
                            "Ganti unit", JOptionPane.QUESTION_MESSAGE, null, pilihan, pilihan[0]);
                    if (m instanceof Motor baru) {
                        Tugas.jalankan(induk, null, () -> {
                            layanan.booking.gantiUnit(b.id(), baru.getId());
                            return true;
                        }, ok -> {
                            Ui.sukses(induk, "Unit booking " + b.nomor() + " diganti menjadi " + baru.getPelat() + ".");
                            sesudah.run();
                        });
                    }
                });
    }

    static void batalkan(JComponent induk, Layanan layanan, Booking b, Runnable sesudah) {
        if (!Ui.konfirmasi(induk, "Batalkan booking " + b.nomor() + " atas nama " + b.namaPelanggan() + "?")) {
            return;
        }
        Tugas.jalankan(induk, null, () -> {
            layanan.booking.batalkan(b.id());
            return true;
        }, ok -> {
            Ui.sukses(induk, "Booking " + b.nomor() + " dibatalkan.");
            sesudah.run();
        });
    }
}
