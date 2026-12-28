package id.lancarjaya.ui;

import id.lancarjaya.model.Motor;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.model.Perawatan;
import id.lancarjaya.model.StatusMotor;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.util.Format;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** P4 Perawatan. */
class PerawatanPanel extends JPanel {

    private final Layanan layanan;
    private final Pengguna pengguna;
    private final Ui.Tabel<Motor> perlu = new Ui.Tabel<>(m -> new Object[]{m.getPelat(), m.getNama(),
            m.getKmTerakhir(), m.getKmTerakhir() - m.getKmServisTerakhir()},
            "Pelat", "Nama unit", "Km terakhir", "Km sejak servis");
    private final Ui.Tabel<Perawatan> jadwal = new Ui.Tabel<>(p -> new Object[]{p.pelat(),
            Format.tanggal(p.tanggalMulai()), Format.tanggal(p.tanggalSelesai()), p.jenis(),
            Format.rupiah(p.biaya()), p.status(), p.catatan()},
            "Pelat", "Mulai", "Selesai", "Jenis", "Biaya", "Status", "Catatan");

    private final JComboBox<Motor> motor = new JComboBox<>();
    private final JSpinner mulai = Ui.pemilihTanggal(LocalDate.now());
    private final JSpinner selesai = Ui.pemilihTanggal(LocalDate.now());
    private final JTextField jenis = new JTextField(14);
    private final JTextField biaya = new JTextField("0", 14);
    private final JTextField catatan = new JTextField(14);

    private final JButton buat = Ui.tombolUtama("Buat jadwal", this::buat);
    private final JButton mulaiServis = Ui.tombol("Mulai servis", this::mulaiServis);
    private final JButton selesaikan = Ui.tombol("Selesaikan servis", this::selesaikan);

    PerawatanPanel(Layanan layanan, Pengguna pengguna) {
        this.layanan = layanan;
        this.pengguna = pengguna;
        motor.setPreferredSize(new Dimension(200, 30));
        perlu.saatDipilih(m -> {
            for (int i = 0; i < motor.getItemCount(); i++) {
                if (motor.getItemAt(i).getId() == m.getId()) {
                    motor.setSelectedIndex(i);
                }
            }
        });
        jadwal.saatDipilih(p -> {
            biaya.setText(p.biaya().toPlainString());
            catatan.setText(p.catatan());
        });
        perlu.setPreferredSize(new Dimension(400, 170));

        JPanel atas = new JPanel(new BorderLayout(0, 4));
        atas.add(new JLabel("Motor berstatus Perlu Servis"), BorderLayout.NORTH);
        atas.add(perlu, BorderLayout.CENTER);
        JPanel bawah = new JPanel(new BorderLayout(0, 4));
        bawah.add(Ui.baris(new JLabel("Jadwal perawatan:"), mulaiServis, selesaikan), BorderLayout.NORTH);
        bawah.add(jadwal, BorderLayout.CENTER);
        JPanel tengah = new JPanel(new BorderLayout(0, 12));
        tengah.add(atas, BorderLayout.NORTH);
        tengah.add(bawah, BorderLayout.CENTER);

        JPanel isi = new JPanel(new BorderLayout(14, 0));
        isi.add(tengah, BorderLayout.CENTER);
        isi.add(Ui.samping("Perawatan",
                Ui.form("Unit", motor, "Tanggal mulai", mulai, "Tanggal selesai", selesai, "Jenis", jenis,
                        "Biaya", biaya, "Catatan", catatan),
                buat), BorderLayout.EAST);
        Ui.halaman(this, "Perawatan",
                "Untuk menyelesaikan servis, pilih jadwal lalu sesuaikan biaya dan catatan di kanan.", isi);
        muat();
    }

    private record Data(List<Motor> motor, List<Perawatan> jadwal, List<Motor> perlu) {
    }

    private void muat() {
        Tugas.jalankan(this, null, () -> new Data(layanan.armada.cariMotor("", null, null, null, false),
                layanan.perawatan.semua(),
                layanan.armada.cariMotor("", StatusMotor.PERLU_SERVIS, null, null, true)), d -> {
            Ui.isiCombo(motor, d.motor().stream().filter(Motor::isAktif).toList());
            perlu.isi(d.perlu());
            jadwal.isi(d.jadwal());
            jenis.setText("");
            biaya.setText("0");
            catatan.setText("");
        });
    }

    private void buat() {
        Ui.periksa(this, () -> {
            Motor m = Ui.wajibPilih(motor, "Unit");
            LocalDate a = Ui.tanggal(mulai);
            LocalDate b = Ui.tanggal(selesai);
            BigDecimal n = Format.uang(biaya.getText(), "Biaya");
            String j = jenis.getText();
            String c = catatan.getText();
            Tugas.jalankan(this, buat, () -> {
                layanan.perawatan.jadwalkan(m.getId(), pengguna.id(), a, b, j, c, n);
                return true;
            }, ok -> {
                Ui.sukses(this, "Jadwal perawatan tersimpan.");
                muat();
            });
        });
    }

    private void mulaiServis() {
        Ui.periksa(this, () -> {
            Perawatan p = Ui.wajibPilih(jadwal, "jadwal");
            if (!Ui.konfirmasi(this, "Mulai servis untuk " + p.pelat() + "?")) {
                return;
            }
            Tugas.jalankan(this, mulaiServis, () -> {
                layanan.perawatan.mulai(p.id());
                return true;
            }, ok -> {
                Ui.sukses(this, "Servis dimulai. Motor berstatus Servis.");
                muat();
            });
        });
    }

    private void selesaikan() {
        Ui.periksa(this, () -> {
            Perawatan p = Ui.wajibPilih(jadwal, "jadwal");
            BigDecimal n = Format.uang(biaya.getText(), "Biaya");
            String c = catatan.getText();
            if (!Ui.konfirmasi(this, "Selesaikan servis " + p.pelat() + "?")) {
                return;
            }
            Tugas.jalankan(this, selesaikan, () -> {
                layanan.perawatan.selesaikan(p.id(), c, n);
                return true;
            }, ok -> {
                Ui.sukses(this, "Servis selesai. Motor berstatus Tersedia.");
                muat();
            });
        });
    }
}
