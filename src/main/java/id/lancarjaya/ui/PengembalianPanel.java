package id.lancarjaya.ui;

import id.lancarjaya.model.Booking;
import id.lancarjaya.model.Denda;
import id.lancarjaya.model.Pengguna;
import id.lancarjaya.model.StatusBooking;
import id.lancarjaya.service.Layanan;
import id.lancarjaya.service.PengembalianService.Tagihan;
import id.lancarjaya.util.Format;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/** P3 Pengembalian dan pembayaran. Hanya booking berstatus Berjalan yang ditampilkan. */
class PengembalianPanel extends JPanel {

    private final Layanan layanan;
    private final Pengguna pengguna;
    private final Ui.Tabel<Booking> tabel = new Ui.Tabel<>(b -> new Object[]{b.nomor(), b.namaPelanggan(),
            b.pelat(), Format.waktu(b.selesai()), Format.rupiah(b.total())},
            "No.", "Pelanggan", "Pelat", "Jadwal kembali", "Total sewa");

    private final JSpinner waktu = Ui.pemilihWaktu(LocalDateTime.now());
    private final JTextField kmAkhir = new JTextField(14);
    private final JComboBox<String> kondisi = new JComboBox<>(new String[]{"Baik", "Rusak"});
    private final JTextField dendaRusak = new JTextField("0", 14);
    private final JTextField keterangan = new JTextField(14);
    private final JButton simpan = Ui.tombolUtama("Simpan pengembalian", this::simpanPengembalian);

    private final JLabel tagihan = new JLabel("Pilih booking pada tabel.");
    private final JTextField jumlah = new JTextField(14);
    private final JButton bayar = Ui.tombolUtama("Bayar", this::bayar);

    private Tagihan aktif;

    PengembalianPanel(Layanan layanan, Pengguna pengguna) {
        this.layanan = layanan;
        this.pengguna = pengguna;
        kondisi.addActionListener(e -> aturKerusakan());
        tabel.saatDipilih(b -> muatTagihan(b.id()));
        tagihan.setVerticalAlignment(SwingConstants.TOP);

        JScrollPane ringkasan = new JScrollPane(tagihan);
        ringkasan.setPreferredSize(new Dimension(360, 230));
        ringkasan.setBorder(BorderFactory.createTitledBorder("Tagihan"));
        JPanel pembayaran = new JPanel(new BorderLayout(0, 8));
        pembayaran.add(ringkasan, BorderLayout.CENTER);
        JPanel formBayar = new JPanel(new BorderLayout(0, 6));
        formBayar.add(Ui.form("Jumlah bayar", jumlah), BorderLayout.CENTER);
        formBayar.add(bayar, BorderLayout.SOUTH);
        pembayaran.add(formBayar, BorderLayout.SOUTH);

        JPanel formKembali = new JPanel(new BorderLayout(0, 8));
        formKembali.setBorder(BorderFactory.createTitledBorder("Pengembalian"));
        formKembali.add(Ui.form("Waktu kembali", waktu, "Km akhir", kmAkhir, "Kondisi akhir", kondisi,
                "Denda kerusakan", dendaRusak, "Keterangan", keterangan), BorderLayout.NORTH);
        formKembali.add(simpan, BorderLayout.SOUTH);

        JPanel bawah = new JPanel(new GridLayout(1, 2, 14, 0));
        bawah.add(formKembali);
        bawah.add(pembayaran);

        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.add(tabel, BorderLayout.CENTER);
        isi.add(bawah, BorderLayout.SOUTH);
        Ui.halaman(this, "Pengembalian & Pembayaran",
                "Catat pengembalian dahulu, lalu terima pembayaran (boleh bertahap).", isi);
        setelTombol(null);
        muat();
    }

    private void aturKerusakan() {
        boolean rusak = kondisi.getSelectedIndex() == 1;
        dendaRusak.setEnabled(rusak);
        keterangan.setEnabled(rusak);
        if (!rusak) {
            dendaRusak.setText("0");
            keterangan.setText("");
        }
    }

    private void setelTombol(Tagihan t) {
        aktif = t;
        boolean belumKembali = t != null && t.pengembalian() == null;
        boolean sudahKembali = t != null && t.pengembalian() != null;
        for (JComponent c : new JComponent[]{simpan, waktu, kmAkhir, kondisi}) {
            c.setEnabled(belumKembali);
        }
        bayar.setEnabled(sudahKembali);
        jumlah.setEnabled(sudahKembali);
        aturKerusakan();
        if (!belumKembali) {
            dendaRusak.setEnabled(false);
            keterangan.setEnabled(false);
        }
    }

    private void muat() {
        Tugas.jalankan(this, null,
                () -> layanan.booking.cari("", "", StatusBooking.BERJALAN, null, null), daftar -> {
            tabel.isi(daftar);
            tagihan.setText("Pilih booking pada tabel.");
            jumlah.setText("");
            setelTombol(null);
        });
    }

    private void muatTagihan(int bookingId) {
        setelTombol(null);
        Tugas.jalankan(this, null, () -> layanan.pengembalian.tagihan(bookingId), this::tampilkan);
    }

    private void tampilkan(Tagihan t) {
        // Abaikan hasil lama bila pengguna sudah memilih baris lain.
        if (tabel.terpilih() == null || tabel.terpilih().id() != t.booking().id()) {
            return;
        }
        setelTombol(t);
        kondisi.setSelectedIndex(t.pengembalian() != null && t.pengembalian().rusak() ? 1 : 0);
        dendaRusak.setEnabled(false);
        keterangan.setEnabled(false);
        if (t.pengembalian() == null) {
            aturKerusakan();
            Ui.setWaktu(waktu, LocalDateTime.now());
            kmAkhir.setText("");
        } else {
            Ui.setWaktu(waktu, t.pengembalian().waktu());
            kmAkhir.setText(String.valueOf(t.pengembalian().kmAkhir()));
        }
        StringBuilder s = new StringBuilder("<html><table cellpadding='2'>");
        baris(s, "Serah terima", Format.waktu(t.serahTerima().waktu()) + " (km " + t.serahTerima().kmAwal() + ")");
        baris(s, "Total sewa", Format.rupiah(t.booking().total()));
        for (Denda d : t.denda()) {
            baris(s, "Denda " + d.jenis().toLowerCase(), Format.rupiah(d.jumlah()) + " - " + aman(d.keterangan()));
        }
        baris(s, "Tagihan", Format.rupiah(t.total()));
        baris(s, "Sudah dibayar", Format.rupiah(t.dibayar()));
        baris(s, "<b>Sisa</b>", "<b>" + Format.rupiah(t.sisa()) + "</b>");
        s.append("</table>");
        if (t.pengembalian() == null) {
            s.append("<p>Motor belum dicatat kembali.</p>");
        }
        tagihan.setText(s.append("</html>").toString());
        jumlah.setText(t.pengembalian() == null ? "" : t.sisa().toPlainString());
    }

    private static void baris(StringBuilder s, String a, String b) {
        s.append("<tr><td>").append(a).append("</td><td>").append(b).append("</td></tr>");
    }

    private static String aman(String teks) {
        return teks.replace("&", "&amp;").replace("<", "&lt;");
    }

    private void simpanPengembalian() {
        Ui.periksa(this, () -> {
            Booking b = Ui.wajibPilih(tabel, "booking");
            LocalDateTime w = Ui.waktu(waktu);
            int km = Format.bulat(kmAkhir.getText(), "Km akhir");
            boolean rusak = kondisi.getSelectedIndex() == 1;
            BigDecimal denda = rusak ? Format.uang(dendaRusak.getText(), "Denda kerusakan") : BigDecimal.ZERO;
            String ket = keterangan.getText();
            if (!Ui.konfirmasi(this, "Simpan pengembalian " + b.nomor() + "? Data tidak dapat diubah lagi.")) {
                return;
            }
            Tugas.jalankan(this, simpan, () -> {
                String p = layanan.pengembalian.kembalikan(b.id(), pengguna.id(), w, km, rusak, denda, ket);
                return p == null ? "" : p;
            }, peringatan -> {
                Ui.sukses(this, "Pengembalian tersimpan.");
                if (!peringatan.isEmpty()) {
                    Ui.peringatan(this, peringatan);
                }
                muatTagihan(b.id());
            });
        });
    }

    private void bayar() {
        Ui.periksa(this, () -> {
            if (aktif == null) {
                return;
            }
            int id = aktif.booking().id();
            BigDecimal n = Format.uang(jumlah.getText(), "Jumlah bayar");
            Tugas.jalankan(this, bayar, () -> layanan.pengembalian.bayar(id, pengguna.id(), n), h -> {
                if (h.lunas()) {
                    Ui.sukses(this, "Lunas. Booking Selesai, motor berstatus " + h.statusMotor() + ".");
                    muat();
                } else {
                    Ui.sukses(this, "Pembayaran tersimpan. Sisa " + Format.rupiah(h.sisa()) + ".");
                    muatTagihan(id);
                }
            });
        });
    }
}
