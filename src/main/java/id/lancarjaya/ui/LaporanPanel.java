package id.lancarjaya.ui;

import id.lancarjaya.model.Kategori;
import id.lancarjaya.service.LaporanService.Laporan;
import id.lancarjaya.service.Layanan;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;
import java.text.MessageFormat;
import java.time.LocalDate;

/** Laporan berparameter dengan pratinjau dan cetak (fasilitas cetak Swing). */
class LaporanPanel extends JPanel {

    private final Layanan layanan;
    private final JComboBox<String> jenis = new JComboBox<>(new String[]{"L1 Pendapatan sewa",
            "L2 Pemakaian unit"});
    private final JSpinner awal = Ui.pemilihTanggal(LocalDate.now().withDayOfMonth(1));
    private final JSpinner akhir = Ui.pemilihTanggal(LocalDate.now());
    private final JComboBox<Object> tipe = new JComboBox<>(new Object[]{"Semua", Kategori.MATIC,
            Kategori.MANUAL});
    private final JButton tampil = Ui.tombolUtama("Tampilkan pratinjau", this::tampilkan);
    private final JButton cetak = Ui.tombol("Cetak", this::cetak);
    private final JEditorPane pratinjau = new JEditorPane("text/html", "");

    LaporanPanel(Layanan layanan) {
        this.layanan = layanan;
        pratinjau.setEditable(false);
        cetak.setEnabled(false);
        // Parameter berubah: pratinjau lama tidak boleh dicetak.
        jenis.addActionListener(e -> bersihkan());
        tipe.addActionListener(e -> bersihkan());
        awal.addChangeListener(e -> bersihkan());
        akhir.addChangeListener(e -> bersihkan());

        JPanel isi = new JPanel(new BorderLayout(0, 8));
        isi.add(Ui.baris(jenis, new JLabel("Dari"), awal, new JLabel("s.d."), akhir, new JLabel("Tipe"),
                tipe, tampil, cetak), BorderLayout.NORTH);
        isi.add(new JScrollPane(pratinjau), BorderLayout.CENTER);
        Ui.halaman(this, "Laporan", "Pratinjau sama dengan hasil cetak.", isi);
    }

    private void bersihkan() {
        pratinjau.setText("");
        cetak.setEnabled(false);
    }

    private void tampilkan() {
        Ui.periksa(this, () -> {
            LocalDate a = Ui.tanggal(awal);
            LocalDate b = Ui.tanggal(akhir);
            Kategori k = tipe.getSelectedItem() instanceof Kategori x ? x : null;
            boolean pendapatan = jenis.getSelectedIndex() == 0;
            bersihkan();
            Tugas.jalankan(this, tampil, () -> pendapatan ? layanan.laporan.pendapatan(a, b, k)
                    : layanan.laporan.pemakaian(a, b, k), l -> {
                pratinjau.setText(html(l));
                pratinjau.setCaretPosition(0);
                cetak.setEnabled(!l.kosong());
            });
        });
    }

    static String html(Laporan l) {
        StringBuilder s = new StringBuilder("<html><body style='font-family:sans-serif;font-size:11px;margin:12px'>");
        s.append("<h2 style='text-align:center;margin:0'>Rental Motor Lancar Jaya</h2>")
                .append("<h3 style='text-align:center;margin:4px 0 10px 0'>").append(l.judul()).append("</h3>");
        l.parameter().forEach(p -> s.append("<div>").append(p).append("</div>"));
        if (l.kosong()) {
            s.append("<p><i>Data tidak ditemukan</i></p>");
        } else {
            s.append("<table width='100%' border='1' cellspacing='0' cellpadding='4' style='margin-top:8px'><tr>");
            l.kolom().forEach(k -> s.append("<th bgcolor='#dde7f0'>").append(k).append("</th>"));
            s.append("</tr>");
            for (var baris : l.baris()) {
                s.append("<tr>");
                for (String sel : baris) {
                    boolean angka = sel.startsWith("Rp ") || sel.matches("[\\d,]+%?");
                    s.append(angka ? "<td align='right'>" : "<td>")
                            .append(sel.replace("&", "&amp;").replace("<", "&lt;")).append("</td>");
                }
                s.append("</tr>");
            }
            s.append("</table>");
        }
        l.total().forEach(t -> s.append("<p style='margin:6px 0 0 0'><b>").append(t).append("</b></p>"));
        return s.append("</body></html>").toString();
    }

    private void cetak() {
        try {
            if (pratinjau.print(null, new MessageFormat("Halaman {0}"))) {
                Ui.sukses(this, "Laporan dikirim ke pencetak.");
            }
        } catch (PrinterException e) {
            Ui.gagal(this, "Laporan tidak dapat dicetak. Periksa pencetak Anda.");
        }
    }
}
