package id.lancarjaya.ui;

import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.model.StatusBooking;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.util.Format;

import javax.swing.*;
import java.awt.*;

/**
 * P2 Serah terima. Hanya booking berstatus Dipesan yang ditampilkan.
 */
class SerahTerimaPanel extends JPanel {

    private final Layanan layanan;
    private final Pengguna pengguna;
    private final Ui.Tabel<Booking> tabel = new Ui.Tabel<>(b -> new Object[]{b.nomor(), b.namaPelanggan(),
        b.pelat(), Format.waktu(b.mulai()), Format.waktu(b.selesai()), Format.rupiah(b.total())},
            "No.", "Pelanggan", "Pelat", "Mulai", "Selesai", "Total");
    private final JLabel info = new JLabel("Pilih booking.");
    private final JCheckBox identitas = new JCheckBox("KTP/SIM C asli diperiksa");
    private final JTextField kmAwal = new JTextField(16);
    private final JTextField kondisi = new JTextField(16);
    private final JTextField kelengkapan = new JTextField(16);
    private final JButton simpan = Ui.tombolUtama("Serahkan motor", this::simpan);

    SerahTerimaPanel(Layanan layanan, Pengguna pengguna) {
        this.layanan = layanan;
        this.pengguna = pengguna;
        info.setPreferredSize(new Dimension(200, 56));
        tabel.saatDipilih(this::pilih);

        JPanel tengah = new JPanel(new BorderLayout(0, 8));
        tengah.add(Ui.baris(
                Ui.tombol("Ganti unit", () -> Ui.periksa(this, ()
                        -> GantiUnit.ganti(this, layanan, Ui.wajibPilih(tabel, "booking"), this::muat))),
                Ui.tombol("Batalkan booking", () -> Ui.periksa(this, ()
                        -> GantiUnit.batalkan(this, layanan, Ui.wajibPilih(tabel, "booking"), this::muat)))),
                BorderLayout.NORTH);
        tengah.add(tabel, BorderLayout.CENTER);

        JPanel isi = new JPanel(new BorderLayout(14, 0));
        isi.add(tengah, BorderLayout.CENTER);
        isi.add(Ui.samping("Kondisi awal",
                Ui.form("Unit", info, "Identitas", identitas, "Km awal", kmAwal, "Kondisi", kondisi,
                        "Kelengkapan", kelengkapan), simpan), BorderLayout.EAST);
        Ui.halaman(this, "Serah Terima", "Serahkan motor untuk booking berstatus Dipesan.", isi);
        muat();
    }

    private void muat() {
        Tugas.jalankan(this, null,
                () -> layanan.booking.cari("", "", StatusBooking.DIPESAN, null, null), daftar -> {
                    tabel.isi(daftar);
                    info.setText("Pilih booking.");
                    identitas.setSelected(false);
                    kmAwal.setText("");
                    kondisi.setText("");
                    kelengkapan.setText("");
                });
    }

    private void pilih(Booking b) {
        identitas.setSelected(false);
        Tugas.jalankan(this, null, () -> layanan.serahTerima.motorBooking(b.id()), m -> {
            info.setText("<html>" + m.getPelat() + "<br>Status: <b>" + m.getStatus() + "</b><br>Km terakhir: "
                    + m.getKmTerakhir() + "</html>");
            kmAwal.setText(String.valueOf(m.getKmTerakhir()));
        });
    }

    private void simpan() {
        Ui.periksa(this, () -> {
            Booking b = Ui.wajibPilih(tabel, "booking");
            boolean diperiksa = identitas.isSelected();
            int km = Format.bulat(kmAwal.getText(), "Km awal");
            String k = kondisi.getText();
            String l = kelengkapan.getText();
            Tugas.jalankan(this, simpan, () -> {
                layanan.serahTerima.serahkan(b.id(), pengguna.id(), diperiksa, km, k, l);
                return true;
            }, ok -> {
                Ui.sukses(this, "Motor diserahkan. Booking " + b.nomor() + " berstatus Berjalan.");
                muat();
            });
        });
    }
}
