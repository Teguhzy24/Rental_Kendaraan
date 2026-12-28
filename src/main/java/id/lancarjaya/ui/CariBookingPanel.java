package id.lancarjaya.ui;

import id.lancarjaya.model.Booking;
import id.lancarjaya.model.StatusBooking;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.util.Format;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;

class CariBookingPanel extends JPanel {

    private final Layanan layanan;
    private final JTextField nama = new JTextField(16);
    private final JTextField pelat = new JTextField(10);
    private final JComboBox<Object> status = new JComboBox<>();
    private final JCheckBox pakaiRentang = new JCheckBox("Jadwal antara");
    private final JSpinner dari = Ui.pemilihTanggal(LocalDate.now().withDayOfMonth(1));
    private final JSpinner sampai = Ui.pemilihTanggal(LocalDate.now());
    private final JButton cari = Ui.tombolUtama("Cari", this::cari);
    private final Ui.Tabel<Booking> tabel = new Ui.Tabel<>(b -> new Object[]{b.nomor(), b.namaPelanggan(),
            b.pelat(), Format.waktu(b.mulai()), Format.waktu(b.selesai()), b.hari(),
            Format.rupiah(b.total()), b.status()},
            "No.", "Pelanggan", "Pelat", "Mulai", "Selesai", "Hari", "Total sewa", "Status");

    CariBookingPanel(Layanan layanan) {
        this.layanan = layanan;
        status.addItem("Semua status");
        for (StatusBooking s : StatusBooking.values()) {
            status.addItem(s);
        }
        nama.addActionListener(e -> cari());
        pelat.addActionListener(e -> cari());
        dari.setEnabled(false);
        sampai.setEnabled(false);
        pakaiRentang.addActionListener(e -> {
            dari.setEnabled(pakaiRentang.isSelected());
            sampai.setEnabled(pakaiRentang.isSelected());
        });

        JPanel filter = new JPanel(new GridLayout(0, 1));
        filter.add(Ui.baris(new JLabel("Pelanggan"), nama, new JLabel("Pelat"), pelat, status, cari));
        filter.add(Ui.baris(pakaiRentang, dari, new JLabel("s.d."), sampai));
        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.add(filter, BorderLayout.NORTH);
        isi.add(tabel, BorderLayout.CENTER);
        Ui.halaman(this, "Cari Booking", "Berdasarkan nama pelanggan, pelat, status, dan rentang tanggal.", isi);
        cari();
    }

    private void cari() {
        Ui.periksa(this, () -> {
            String n = nama.getText();
            String p = pelat.getText();
            StatusBooking s = status.getSelectedItem() instanceof StatusBooking x ? x : null;
            LocalDate a = pakaiRentang.isSelected() ? Ui.tanggal(dari) : null;
            LocalDate b = pakaiRentang.isSelected() ? Ui.tanggal(sampai) : null;
            Tugas.jalankan(this, cari, () -> layanan.booking.cari(n, p, s, a, b), tabel::isi);
        });
    }
}
