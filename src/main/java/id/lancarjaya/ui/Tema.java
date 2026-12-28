package id.lancarjaya.ui;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.util.Collections;
import java.util.Locale;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.UIManager;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;

/** Warna, huruf, dan gaya tombol datar. Hanya memakai Swing bawaan agar sama di semua sistem operasi. */
public final class Tema {

    public static final Color UTAMA = new Color(0x0F4C81);
    public static final Color LATAR_SISI = new Color(0x102A43);
    public static final Color REDUP = new Color(0x627D98);
    public static final Color LATAR = new Color(0xF5F7FA);
    public static final Color GARIS = new Color(0xCBD2D9);
    private static final Color TOMBOL = Color.WHITE;

    private Tema() {
    }

    public static void pasang() {
        Locale.setDefault(Locale.forLanguageTag("id-ID"));
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // Tetap memakai tampilan bawaan bila gagal.
        }
        FontUIResource biasa = new FontUIResource(Font.SANS_SERIF, Font.PLAIN, 13);
        for (Object kunci : Collections.list(UIManager.getDefaults().keys())) {
            if (UIManager.get(kunci) instanceof FontUIResource) {
                UIManager.put(kunci, biasa);
            }
        }
        for (String k : new String[]{"Panel", "OptionPane", "TabbedPane", "ScrollPane", "CheckBox",
                "Viewport", "Label"}) {
            UIManager.put(k + ".background", LATAR);
        }
        UIManager.put("TabbedPane.selected", Color.WHITE);
        UIManager.put("Table.background", Color.WHITE);
        UIManager.put("Table.gridColor", new Color(0xE4E7EB));
        UIManager.put("Table.selectionBackground", new Color(0xD6E6F5));
        UIManager.put("Table.selectionForeground", Color.BLACK);
        UIManager.put("TableHeader.background", new Color(0xE9EEF4));
        UIManager.put("OptionPane.yesButtonText", "Ya");
        UIManager.put("OptionPane.noButtonText", "Tidak");
        UIManager.put("OptionPane.cancelButtonText", "Batal");
    }

    static JButton tombol(String teks) {
        JButton b = new JButton(teks) {
            @Override
            protected void paintComponent(Graphics g) {
                // Tombol nonaktif tampil pudar, termasuk tombol berwarna.
                g.setColor(isEnabled() ? getBackground() : GARIS);
                g.fillRect(0, 0, getWidth(), getHeight());
                super.paintComponent(g);
            }
        };
        b.setUI(new BasicButtonUI());
        datar(b);
        b.setContentAreaFilled(false);
        b.setOpaque(false);
        b.setBackground(TOMBOL);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(GARIS),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)));
        return b;
    }

    static void gayaSisi(AbstractButton b) {
        b.setUI(b instanceof JButton ? new BasicButtonUI() : new BasicToggleButtonUI());
        datar(b);
        b.setOpaque(true);
        b.setBackground(LATAR_SISI);
        b.setForeground(Color.WHITE);
        b.setBorder(BorderFactory.createEmptyBorder(9, 12, 9, 12));
    }

    private static void datar(AbstractButton b) {
        b.setFocusPainted(false);
        b.setRolloverEnabled(false);
    }
}
