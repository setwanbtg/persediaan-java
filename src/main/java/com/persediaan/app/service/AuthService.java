package com.persediaan.app.service;

import com.persediaan.app.db.DatabaseHelper;
import com.persediaan.app.model.AppUser;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * Menyimpan sesi user yang sedang login dan menyediakan operasi
 * autentikasi & manajemen user (khusus admin). Padanan dari
 * auth_service.dart; ChangeNotifier/Provider digantikan pola singleton
 * sederhana karena JavaFX tidak memakai state-management ala Flutter.
 */
public class AuthService {

    private static AuthService instance;

    private AppUser currentUser;

    private AuthService() {
    }

    public static synchronized AuthService getInstance() {
        if (instance == null) {
            instance = new AuthService();
        }
        return instance;
    }

    public AppUser getCurrentUser() {
        return currentUser;
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public boolean login(String username, String password) {
        Connection c = DatabaseHelper.getInstance().getConnection();
        String hash = DatabaseHelper.hashPassword(password);
        String sql = "SELECT * FROM users WHERE username = ? AND password_hash = ? AND is_active = 1 LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, hash);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return false;
                }
                currentUser = mapRow(rs);
                return true;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal login: " + e.getMessage(), e);
        }
    }

    public void logout() {
        currentUser = null;
    }

    public List<AppUser> getAllUsers() {
        List<AppUser> result = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY username ASC";
        try (Statement st = DatabaseHelper.getInstance().getConnection().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                result.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil daftar user: " + e.getMessage(), e);
        }
        return result;
    }

    public int createUser(String username, String password, String namaLengkap, String role) {
        String sql = "INSERT INTO users (username, password_hash, nama_lengkap, role, is_active) VALUES (?, ?, ?, ?, 1)";
        try (PreparedStatement ps = DatabaseHelper.getInstance().getConnection()
                .prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, DatabaseHelper.hashPassword(password));
            ps.setString(3, namaLengkap);
            ps.setString(4, role);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal membuat user (username mungkin sudah dipakai): " + e.getMessage(), e);
        }
    }

    public void setActive(int userId, boolean active) {
        String sql = "UPDATE users SET is_active = ? WHERE id = ?";
        try (PreparedStatement ps = DatabaseHelper.getInstance().getConnection().prepareStatement(sql)) {
            ps.setInt(1, active ? 1 : 0);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengubah status user: " + e.getMessage(), e);
        }
    }

    public void resetPassword(int userId, String newPassword) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (PreparedStatement ps = DatabaseHelper.getInstance().getConnection().prepareStatement(sql)) {
            ps.setString(1, DatabaseHelper.hashPassword(newPassword));
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Gagal reset password: " + e.getMessage(), e);
        }
    }

    private AppUser mapRow(ResultSet rs) throws SQLException {
        return new AppUser(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("password_hash"),
                rs.getString("nama_lengkap"),
                rs.getString("role"),
                rs.getInt("is_active") == 1
        );
    }
}
