package id.lancarjaya.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.text.ParseException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.function.Function;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SpinnerDateModel;
import javax.swing.table.DefaultTableModel;

import id.lancarjaya.service.AturanException;

/** Komponen kecil yang dipakai bersama oleh semua form. */
final class Ui {

    private Ui() {
    }

    // ---- Pesan ----

    static void sukses(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Berhasil", JOptionPane.INFORMATION_MESSAGE);
    }

    static void peringatan(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Peringatan", JOptionPane.WARNING_MESSAGE);
    }

    static void gagal(Component induk, String pesan) {
        JOptionPane.showMessageDialog(induk, pesan, "Gagal", JOptionPane.ERROR_MESSAGE);
    }

    static boolean konfirmasi(Component induk, String pertanyaan) {
        return JOptionPane.showConfirmDialog(induk, pertanyaan, "Konfirmasi", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Membaca isian; kesalahan format ditampilkan dan menghasilkan false. */
    static boolean periksa(Component induk, Runnable baca) {
        try {
            baca.run();
            return true;
        } catch (AturanException e) {
            gagal(induk, e.getMessage());
            return false;
        }
    }

    // ---- Tombol dan judul ----

    static JButton tombol(String teks, Runnable aksi) {
        JButton b = Tema.tombol(teks);
        b.addActionListener(e -> aksi.run());
        return b;
    }

    static JButton tombolUtama(String teks, Runnable aksi) {
        JButton b = tombol(teks, aksi);
        b.setBackground(Tema.UTAMA);
        b.setForeground(Color.WHITE);
        return b;
    }

    static JPanel baris(Component... isi) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        for (Component c : isi) {
            p.add(c);
        }
        return p;
    }

    /** Kerangka halaman: judul di atas, isi di tengah. */
    static JPanel halaman(JPanel p, String judul, String keterangan, JComponent isi) {
        p.setLayout(new BorderLayout(0, 14));
        p.setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 22));
        JLabel j = new JLabel(judul);
        j.setFont(j.getFont().deriveFont(Font.BOLD, 22f));
        JLabel k = new JLabel(keterangan);
        k.setForeground(Tema.REDUP);
        JPanel atas = new JPanel(new GridLayout(0, 1, 0, 2));
        atas.add(j);
        atas.add(k);
        p.add(atas, BorderLayout.NORTH);
        p.add(isi, BorderLayout.CENTER);
        return p;
    }

    /** Form berlabel. Argumen berpasangan: teks label, komponen. */
    static JPanel form(Object... pasangan) {
        JPanel p = new JPanel(new GridBagLayout());
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 8);
        g.anchor = GridBagConstraints.WEST;
        for (int i = 0; i < pasangan.length; i += 2) {
            g.gridy = i / 2;
            g.gridx = 0;
            g.weightx = 0;
            g.fill = GridBagConstraints.NONE;
            p.add(new JLabel((String) pasangan[i]), g);
            g.gridx = 1;
            g.weightx = 1;
            g.fill = GridBagConstraints.HORIZONTAL;
            p.add((Component) pasangan[i + 1], g);
        }
        return p;
    }

    /** Panel form di sisi kanan halaman dengan tombol di bawahnya. */
    static JComponent samping(String judul, JPanel form, JButton... tombol) {
        JPanel tombolPanel = new JPanel(new GridLayout(0, 1, 0, 6));
        for (JButton b : tombol) {
            tombolPanel.add(b);
        }
        JPanel isi = new JPanel(new BorderLayout(0, 12));
        isi.add(form, BorderLayout.NORTH);
        JPanel bawah = new JPanel(new BorderLayout());
        bawah.add(tombolPanel, BorderLayout.NORTH);
        isi.add(bawah, BorderLayout.CENTER);
        isi.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        JScrollPane s = new JScrollPane(isi);
        s.setBorder(BorderFactory.createTitledBorder(judul));
        s.setPreferredSize(new Dimension(360, 100));
        s.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    // ---- Tanggal ----

    static JSpinner pemilihWaktu(LocalDateTime awal) {
        return spinner(awal, "dd-MM-yyyy HH:mm");
    }

    static JSpinner pemilihTanggal(LocalDate awal) {
        return spinner(awal.atStartOfDay(), "dd-MM-yyyy");
    }

    private static JSpinner spinner(LocalDateTime awal, String pola) {
        JSpinner s = new JSpinner(new SpinnerDateModel());
        JSpinner.DateEditor editor = new JSpinner.DateEditor(s, pola);
        editor.getFormat().setLenient(false);
        s.setEditor(editor);
        setWaktu(s, awal);
        return s;
    }

    static void setWaktu(JSpinner s, LocalDateTime t) {
        s.setValue(Date.from(t.atZone(ZoneId.systemDefault()).toInstant()));
    }

    static LocalDateTime waktu(JSpinner s) {
        try {
            s.commitEdit();
        } catch (ParseException e) {
            String pola = ((JSpinner.DateEditor) s.getEditor()).getFormat().toPattern();
            throw new AturanException("Format tanggal tidak valid. Gunakan " + pola + ".");
        }
        return LocalDateTime.ofInstant(((Date) s.getValue()).toInstant(), ZoneId.systemDefault())
                .withSecond(0).withNano(0);
    }

    static LocalDate tanggal(JSpinner s) {
        return waktu(s).toLocalDate();
    }

    // ---- Tabel ----

    /** Tabel baca-saja yang menyimpan objek asal tiap baris. */
    static final class Tabel<T> extends JPanel {
        final JTable tabel;
        private final DefaultTableModel model;
        private final Function<T, Object[]> kolom;
        private final List<T> data = new ArrayList<>();
        private final JLabel status = new JLabel(" ");

        Tabel(Function<T, Object[]> kolom, String... judul) {
            super(new BorderLayout(0, 4));
            this.kolom = kolom;
            model = new DefaultTableModel(judul, 0) {
                @Override
                public boolean isCellEditable(int r, int c) {
                    return false;
                }
            };
            tabel = new JTable(model);
            tabel.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            tabel.getTableHeader().setReorderingAllowed(false);
            tabel.setFillsViewportHeight(true);
            tabel.setRowHeight(26);
            status.setForeground(Tema.REDUP);
            add(new JScrollPane(tabel), BorderLayout.CENTER);
            add(status, BorderLayout.SOUTH);
        }

        void isi(List<T> baru) {
            data.clear();
            data.addAll(baru);
            model.setRowCount(0);
            baru.forEach(x -> model.addRow(kolom.apply(x)));
            aturLebar();
            status.setText(baru.isEmpty() ? "Data tidak ditemukan" : baru.size() + " data");
        }

        /** Lebar kolom sebanding dengan isinya agar teks penting tidak terpotong. */
        private void aturLebar() {
            for (int k = 0; k < tabel.getColumnCount(); k++) {
                var kepala = tabel.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(
                        tabel, tabel.getColumnName(k), false, false, -1, k);
                int lebar = kepala.getPreferredSize().width;
                for (int r = 0; r < Math.min(tabel.getRowCount(), 100); r++) {
                    var sel = tabel.prepareRenderer(tabel.getCellRenderer(r, k), r, k);
                    lebar = Math.max(lebar, sel.getPreferredSize().width);
                }
                tabel.getColumnModel().getColumn(k).setPreferredWidth(Math.min(lebar + 16, 260));
            }
        }

        T terpilih() {
            int i = tabel.getSelectedRow();
            return i < 0 ? null : data.get(i);
        }

        void saatDipilih(java.util.function.Consumer<T> aksi) {
            tabel.getSelectionModel().addListSelectionListener(e -> {
                if (!e.getValueIsAdjusting() && terpilih() != null) {
                    aksi.accept(terpilih());
                }
            });
        }
    }

    static <T> T wajibPilih(Tabel<T> t, String nama) {
        T x = t.terpilih();
        if (x == null) {
            throw new AturanException("Pilih " + nama + " pada tabel terlebih dahulu.");
        }
        return x;
    }

    @SuppressWarnings("unchecked")
    static <T> T wajibPilih(JComboBox<T> c, String nama) {
        Object x = c.getSelectedItem();
        if (x == null) {
            throw new AturanException(nama + " wajib dipilih.");
        }
        return (T) x;
    }

    static <T> void isiCombo(JComboBox<T> c, List<T> isi) {
        c.removeAllItems();
        isi.forEach(c::addItem);
        c.setSelectedIndex(-1);
    }
}
