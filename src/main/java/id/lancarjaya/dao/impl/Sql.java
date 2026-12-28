package id.lancarjaya.dao.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Pembantu PreparedStatement. Semua nilai selalu lewat parameter, tidak pernah digabung ke teks SQL. */
final class Sql {

    @FunctionalInterface
    interface Pemeta<T> {
        T petakan(ResultSet r) throws SQLException;
    }

    private Sql() {
    }

    private static void isi(PreparedStatement ps, Object[] nilai) throws SQLException {
        for (int i = 0; i < nilai.length; i++) {
            Object v = nilai[i];
            ps.setObject(i + 1, v instanceof Enum<?> e ? e.name() : v);
        }
    }

    static <T> List<T> daftar(Connection c, String sql, Pemeta<T> pemeta, Object... nilai)
            throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, nilai);
            try (ResultSet r = ps.executeQuery()) {
                List<T> hasil = new ArrayList<>();
                while (r.next()) {
                    hasil.add(pemeta.petakan(r));
                }
                return hasil;
            }
        }
    }

    static <T> T satu(Connection c, String sql, Pemeta<T> pemeta, Object... nilai) throws SQLException {
        List<T> hasil = daftar(c, sql, pemeta, nilai);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    static void jalankan(Connection c, String sql, Object... nilai) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            isi(ps, nilai);
            ps.executeUpdate();
        }
    }

    static int tambah(Connection c, String sql, Object... nilai) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            isi(ps, nilai);
            ps.executeUpdate();
            try (ResultSet r = ps.getGeneratedKeys()) {
                r.next();
                return r.getInt(1);
            }
        }
    }

    static LocalDateTime waktu(ResultSet r, String kolom) throws SQLException {
        return r.getObject(kolom, LocalDateTime.class);
    }

    /** Pola LIKE "mengandung"; karakter % dan _ dari pengguna dianggap huruf biasa. */
    static String mengandung(String kata) {
        String k = kata == null ? "" : kata.trim();
        return "%" + k.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
