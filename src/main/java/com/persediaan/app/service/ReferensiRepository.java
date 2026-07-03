package com.persediaan.app.service;

import com.persediaan.app.db.DatabaseHelper;
import com.persediaan.app.model.Barang;
import com.persediaan.app.model.SatuanKerja;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Kumpulan operasi CRUD untuk referensi Barang dan profil Satuan Kerja.
 * Padanan dari referensi_repository.dart, disederhanakan: seluruh
 * hierarki UAPB/UAPPB-E1/UAPPB-Wilayah/UAKPB dihapus dan digantikan satu
 * profil Satuan Kerja tunggal yang dikelola lewat menu Pengaturan.
 */
public class ReferensiRepository {

    private Connection conn() {
        return DatabaseHelper.getInstance().getConnection();
    }

    // ---------------- Barang ----------------

    public List<Barang> getAllBarang(boolean onlyActive) {
        String sql = "SELECT * FROM barang" + (onlyActive ? " WHERE is_active = 1" : "") + " ORDER BY kode_barang ASC";
        List<Barang> result = new ArrayList<>();
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                result.add(mapBarang(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data barang: " + e.getMessage(), e);
        }
        return result;
    }

    public List<Barang> getAllBarang() {
        return getAllBarang(false);
    }

    public int addBarang(Barang b) {
        String sql = "INSERT INTO barang (kode_barang, nama_barang, satuan, kategori, is_active) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, b.getKodeBarang());
            ps.setString(2, b.getNamaBarang());
            ps.setString(3, b.getSatuan());
            ps.setString(4, b.getKategori());
            ps.setInt(5, b.isActive() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan: kode barang mungkin sudah dipakai.", e);
        }
    }

    public void updateBarang(Barang b) {
        String sql = "UPDATE barang SET kode_barang = ?, nama_barang = ?, satuan = ?, kategori = ?, is_active = ? WHERE id = ?";
        try (PreparedStatement ps = conn().prepareStatement(sql)) {
            ps.setString(1, b.getKodeBarang());
            ps.setString(2, b.getNamaBarang());
            ps.setString(3, b.getSatuan());
            ps.setString(4, b.getKategori());
            ps.setInt(5, b.isActive() ? 1 : 0);
            ps.setInt(6, b.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan: kode barang mungkin sudah dipakai.", e);
        }
    }

    /**
     * Menghapus kode barang hanya diizinkan jika belum memiliki riwayat
     * transaksi (mirip aturan "cleansing" pada aplikasi asli).
     */
    public boolean deleteBarangIfUnused(int barangId) {
        Connection c = conn();
        try {
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM batch_masuk WHERE barang_id = ? LIMIT 1")) {
                ps.setInt(1, barangId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return false;
                }
            }
            try (PreparedStatement ps = c.prepareStatement("SELECT id FROM transaksi_keluar WHERE barang_id = ? LIMIT 1")) {
                ps.setInt(1, barangId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) return false;
                }
            }
            try (PreparedStatement ps = c.prepareStatement("DELETE FROM barang WHERE id = ?")) {
                ps.setInt(1, barangId);
                ps.executeUpdate();
            }
            return true;
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menghapus barang: " + e.getMessage(), e);
        }
    }

    private Barang mapBarang(ResultSet rs) throws SQLException {
        return new Barang(
                rs.getInt("id"),
                rs.getString("kode_barang"),
                rs.getString("nama_barang"),
                rs.getString("satuan"),
                rs.getString("kategori"),
                rs.getInt("is_active") == 1
        );
    }

    // ---------------- Satuan Kerja (profil instansi, menu Pengaturan) ----------------

    /** Mengambil profil satuan kerja yang tersimpan, atau null jika belum diisi. */
    public SatuanKerja getSatuanKerja() {
        String sql = "SELECT * FROM satuan_kerja ORDER BY id ASC LIMIT 1";
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (!rs.next()) return null;
            return new SatuanKerja(
                    rs.getInt("id"),
                    rs.getString("kode_satker"),
                    rs.getString("nama_satker"),
                    rs.getString("alamat"),
                    rs.getString("keterangan")
            );
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil profil satuan kerja: " + e.getMessage(), e);
        }
    }

    /** Menyimpan profil satuan kerja: insert jika belum ada, update jika sudah ada (single row). */
    public void saveSatuanKerja(SatuanKerja sk) {
        SatuanKerja existing = getSatuanKerja();
        try {
            if (existing == null) {
                String sql = "INSERT INTO satuan_kerja (kode_satker, nama_satker, alamat, keterangan) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = conn().prepareStatement(sql)) {
                    ps.setString(1, sk.getKodeSatker());
                    ps.setString(2, sk.getNamaSatker());
                    ps.setString(3, sk.getAlamat());
                    ps.setString(4, sk.getKeterangan());
                    ps.executeUpdate();
                }
            } else {
                String sql = "UPDATE satuan_kerja SET kode_satker = ?, nama_satker = ?, alamat = ?, keterangan = ? WHERE id = ?";
                try (PreparedStatement ps = conn().prepareStatement(sql)) {
                    ps.setString(1, sk.getKodeSatker());
                    ps.setString(2, sk.getNamaSatker());
                    ps.setString(3, sk.getAlamat());
                    ps.setString(4, sk.getKeterangan());
                    ps.setInt(5, existing.getId());
                    ps.executeUpdate();
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan profil satuan kerja: " + e.getMessage(), e);
        }
    }
}
