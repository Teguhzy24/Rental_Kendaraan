package id.lancarjaya.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.SwingConstants;

import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Motor;
import id.lancarjaya.model.Pelanggan;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.model.StatusBooking;
import id.lancarjaya.service.BookingService;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.util.Format;

/**
 * - P1 Booking.
 */
class BookingPanel extends JPanel {

    private final Layanan layanan;
    private final Pengguna pengguna;
    private final JComboBox<Pelanggan> pelanggan = new JComboBox<>();
    private final JComboBox<Motor> motor = new JComboBox<>();
    private final JSpinner mulai;
    private final JSpinner selesai;
    private final JLabel rincian = new JLabel();
    private final JButton simpan = Ui.tombolUtama("Simpan booking", this::simpan);
    private final Ui.Tabel<Booking> tabel = new Ui.Tabel<>(b -> new Object[]{b.nomor(), b.namaPelanggan(),
        b.pelat(), Format.waktu(b.mulai()), Format.waktu(b.selesai()), Format.rupiah(b.total())},
            "No.", "Pelanggan", "Pelat", "Mulai", "Selesai", "Total");

    BookingPanel(Layanan layanan, Pengguna pengguna) {
        this.layanan = layanan;
        this.pengguna = pengguna;
        LocalDateTime awal = LocalDateTime.now().plusHours(1).truncatedTo(ChronoUnit.HOURS);
        mulai = Ui.pemilihWaktu(awal);
        selesai = Ui.pemilihWaktu(awal.plusDays(1));
        motor.addActionListener(e -> hitung());
        mulai.addChangeListener(e -> hitung());
        selesai.addChangeListener(e -> hitung());
        // Lebar tetap agar teks panjang tidak melebarkan panel samping.
        pelanggan.setPreferredSize(new Dimension(200, 30));
        motor.setPreferredSize(new Dimension(200, 30));
        rincian.setVerticalAlignment(SwingConstants.TOP);
        rincian.setPreferredSize(new Dimension(200, 100));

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
        isi.add(Ui.samping("Booking baru",
                Ui.form("Pelanggan", pelanggan, "Unit motor", motor, "Mulai", mulai, "Selesai", selesai,
                        "Rincian", rincian),
                simpan, Ui.tombol("Tambah pelanggan baru", this::pelangganBaru)), BorderLayout.EAST);
        Ui.halaman(this, "Booking", "Tabel menampilkan booking berstatus Dipesan.", isi);
        muat();
    }

    private record Data(List<Pelanggan> pelanggan, List<Motor> motor, List<Booking> booking) {

    }

    private void muat() {
        Tugas.jalankan(this, null, () -> new Data(layanan.pelanggan.cari("", true),
                layanan.armada.cariMotor("", null, null, null, true),
                layanan.booking.cari("", "", StatusBooking.DIPESAN, null, null)), d -> {
            Ui.isiCombo(pelanggan, d.pelanggan());
            Ui.isiCombo(motor, d.motor());
            tabel.isi(d.booking());
            rincian.setText("Pilih unit dan jadwal.");
        });
    }

    /**
     * - Menampilkan jumlah hari, tarif, diskon, dan total sebelum disimpan.
     */
    private void hitung() {
        Motor m = (Motor) motor.getSelectedItem();
        if (m == null) {
            return;
        }
        LocalDateTime a;
        LocalDateTime b;
        try {
            a = Ui.waktu(mulai);
            b = Ui.waktu(selesai);
        } catch (RuntimeException e) {
            rincian.setText(e.getMessage());
            return;
        }
        if (!b.isAfter(a)) {
            rincian.setText("<html>Waktu selesai harus setelah<br>waktu mulai.</html>");
            return;
        }
        try {
            var r = BookingService.hitung(m, m.getTipe().tarifHarian(), a, b);
            rincian.setText("<html>Jumlah hari: " + r.hari()
                    + "<br>Tarif harian: " + Format.rupiah(r.tarifHarian())
                    + "<br>Diskon: " + Format.rupiah(r.diskon())
                    + "<br><b>Total: " + Format.rupiah(r.total()) + "</b></html>");
        } catch (RuntimeException e) {
            rincian.setText(e.getMessage());
        }
    }

    private void simpan() {
        Ui.periksa(this, () -> {
            Pelanggan p = Ui.wajibPilih(pelanggan, "Pelanggan");
            Motor m = Ui.wajibPilih(motor, "Unit motor");
            LocalDateTime a = Ui.waktu(mulai);
            LocalDateTime b = Ui.waktu(selesai);
            Tugas.jalankan(this, simpan,
                    () -> layanan.booking.simpan(p.id(), m.getId(), pengguna.id(), a, b), id -> {
                        Ui.sukses(this, String.format("Booking BK-%05d tersimpan.", id));
                        muat();
                    });
        });
    }

    private void pelangganBaru() {
        PelangganForm form = new PelangganForm();
        tampilkanDialogPelanggan(form);
    }

    private void tampilkanDialogPelanggan(PelangganForm form) {
        if (JOptionPane.showConfirmDialog(this, form.panel, "Pelanggan baru", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
            return;
        }
        Pelanggan p = form.baca();
        Tugas.jalankan(this, null, () -> {
            try {
                return new Hasil(layanan.pelanggan.simpan(p), null);
            } catch (id.lancarjaya.service.AturanException e) {
                return new Hasil(0, e.getMessage());
            }
        }, h -> {
            if (h.galat() != null) {
                // Buka lagi dengan isian yang sama agar tidak perlu mengetik ulang.
                Ui.gagal(this, h.galat());
                tampilkanDialogPelanggan(form);
                return;
            }
            pelanggan.addItem(new Pelanggan(h.id(), p.nama().trim(), p.nik().trim(), p.noSim(),
                    p.telepon(), p.alamat(), true));
            pelanggan.setSelectedIndex(pelanggan.getItemCount() - 1);
        });
    }

    private record Hasil(int id, String galat) {

    }
}
