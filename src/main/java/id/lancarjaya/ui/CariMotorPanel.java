package id.lancarjaya.ui;

import id.lancarjaya.model.Motor;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.util.Format;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

class CariMotorPanel extends JPanel {

    private final Layanan layanan;
    private final JTextField kata = new JTextField(20);
    private final JComboBox<Object> status = new JComboBox<>();
    private final JCheckBox pakaiRentang = new JCheckBox("Tersedia pada");
    private final JSpinner dari;
    private final JSpinner sampai;
    private final JButton cari = Ui.tombolUtama("Cari", this::cari);
    private final Ui.Tabel<Motor> tabel = new Ui.Tabel<>(m -> new Object[]{m.getPelat(), m.getNama(),
            m.getTipe().nama(), m.getTipe().kategori(), Format.rupiah(m.getTipe().tarifHarian()),
            m.isAktif() ? m.getStatus() : "Nonaktif"},
            "Pelat", "Nama unit", "Tipe", "Kategori", "Tarif harian", "Status");

    CariMotorPanel(Layanan layanan) {
        this.layanan = layanan;
        LocalDateTime awal = LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS);
        dari = Ui.pemilihWaktu(awal);
        sampai = Ui.pemilihWaktu(awal.plusDays(1));
        status.addItem("Semua status");
        for (StatusMotor s : StatusMotor.values()) {
            status.addItem(s);
        }
        kata.putClientProperty("JTextField.placeholderText", "Nama, tipe, atau pelat");
        kata.addActionListener(e -> cari());
        dari.setEnabled(false);
        sampai.setEnabled(false);
        pakaiRentang.addActionListener(e -> {
            dari.setEnabled(pakaiRentang.isSelected());
            sampai.setEnabled(pakaiRentang.isSelected());
        });

        JPanel filter = new JPanel(new GridLayout(0, 1));
        filter.add(Ui.baris(kata, status, cari));
        filter.add(Ui.baris(pakaiRentang, dari, new JLabel("s.d."), sampai));
        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.add(filter, BorderLayout.NORTH);
        isi.add(tabel, BorderLayout.CENTER);
        Ui.halaman(this, "Cari Unit Motor", "Termasuk ketersediaan pada rentang waktu tertentu.", isi);
        cari();
    }

    private void cari() {
        Ui.periksa(this, () -> {
            String k = kata.getText();
            StatusMotor s = status.getSelectedItem() instanceof StatusMotor x ? x : null;
            LocalDateTime a = pakaiRentang.isSelected() ? Ui.waktu(dari) : null;
            LocalDateTime b = pakaiRentang.isSelected() ? Ui.waktu(sampai) : null;
            Tugas.jalankan(this, cari, () -> layanan.armada.cariMotor(k, s, a, b, false), tabel::isi);
        });
    }
}
