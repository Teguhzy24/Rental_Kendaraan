package id.lancarjaya.ui;

import javax.swing.JPanel;
import javax.swing.JTextField;

import id.lancarjaya.model.Pelanggan;

/**
 * Isian data pelanggan; dipakai di halaman Pelanggan dan dialog "Pelanggan
 * baru" pada Booking.
 */
final class PelangganForm {

    private final JTextField nama = new JTextField(18);
    private final JTextField nik = new JTextField(18);
    private final JTextField sim = new JTextField(18);
    private final JTextField telepon = new JTextField(18);
    private final JTextField alamat = new JTextField(18);
    final JPanel panel = Ui.form("Nama", nama, "NIK (16 digit)", nik, "Nomor SIM C", sim,
            "Telepon", telepon, "Alamat", alamat);
    private int id;

    void isi(Pelanggan p) {
        id = p == null ? 0 : p.id();
        nama.setText(p == null ? "" : p.nama());
        nik.setText(p == null ? "" : p.nik());
        sim.setText(p == null ? "" : p.noSim());
        telepon.setText(p == null ? "" : p.telepon());
        alamat.setText(p == null ? "" : p.alamat());
    }

    Pelanggan baca() {
        return new Pelanggan(id, nama.getText(), nik.getText(), sim.getText(), telepon.getText(),
                alamat.getText(), true);
    }
}
