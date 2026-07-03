package com.persediaan.app.db;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;

/**
 * Helper tunggal (singleton) untuk mengelola koneksi & skema database SQLite.
 * Padanan langsung dari db_helper.dart pada versi Flutter, disederhanakan:
 * hierarki satker (UAPB/UAPPB-E1/UAPPB-Wilayah/UAKPB) dihapus dan diganti
 * satu tabel profil "satuan_kerja" yang dikelola lewat menu Pengaturan.
 */
public final class DatabaseHelper {

    private static DatabaseHelper instance;

    private Connection connection;
    private final String dbPath;

    private DatabaseHelper() {
        String userHome = System.getProperty("user.home");
        File dbDir = new File(userHome, "AplikasiPersediaanJava");
        if (!dbDir.exists()) {
            dbDir.mkdirs();
        }
        this.dbPath = new File(dbDir, "persediaan.db").getAbsolutePath();
    }

    public static synchronized DatabaseHelper getInstance() {
        if (instance == null) {
            instance = new DatabaseHelper();
        }
        return instance;
    }

    /**
     * Mengembalikan koneksi tunggal yang aktif, membuat skema pada
     * pemanggilan pertama jika database belum ada.
     */
    public synchronized Connection getConnection() {
        try {
            if (connection == null || connection.isClosed()) {
                boolean isNew = !new File(dbPath).exists();
                Class.forName("org.sqlite.JDBC");
                connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath);
                try (Statement st = connection.createStatement()) {
                    st.execute("PRAGMA foreign_keys = ON");
                }
                if (isNew) {
                    createSchema();
                    seedDefaultAdmin();
                    seedReferensiBarang();
                } else {
                    // Migrasi ringan: database lama (dibuat sebelum katalog
                    // referensi barang ditambahkan) tetap diisi otomatis
                    // sekali saja, tanpa menyentuh data yang sudah ada.
                    seedReferensiBarangIfEmpty();
                }
            }
            return connection;
        } catch (ClassNotFoundException | SQLException e) {
            throw new RuntimeException("Gagal membuka koneksi database: " + e.getMessage(), e);
        }
    }

    private void createSchema() throws SQLException {
        try (Statement st = connection.createStatement()) {

            // ---------------- User & Autentikasi ----------------
            st.execute("""
                CREATE TABLE users (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    username TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    nama_lengkap TEXT NOT NULL,
                    role TEXT NOT NULL DEFAULT 'operator',
                    is_active INTEGER NOT NULL DEFAULT 1
                )
            """);

            // ---------------- Profil Satuan Kerja (Pengaturan) ----------------
            // Satu baris profil instansi, dipakai untuk kop laporan. Tidak lagi
            // menjadi referensi wajib pada transaksi (aplikasi bersifat single-instansi).
            st.execute("""
                CREATE TABLE satuan_kerja (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    kode_satker TEXT NOT NULL,
                    nama_satker TEXT NOT NULL,
                    alamat TEXT,
                    keterangan TEXT
                )
            """);

            // ---------------- Referensi Barang ----------------
            st.execute("""
                CREATE TABLE barang (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    kode_barang TEXT NOT NULL UNIQUE,
                    nama_barang TEXT NOT NULL,
                    satuan TEXT NOT NULL,
                    kategori TEXT,
                    is_active INTEGER NOT NULL DEFAULT 1
                )
            """);

            // ---------------- Batch Persediaan Masuk (basis FIFO) ----------------
            st.execute("""
                CREATE TABLE batch_masuk (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    barang_id INTEGER NOT NULL,
                    no_bukti TEXT,
                    tanggal_buku TEXT NOT NULL,
                    jenis_transaksi TEXT NOT NULL,
                    jumlah REAL NOT NULL,
                    sisa_jumlah REAL NOT NULL,
                    harga_satuan REAL NOT NULL,
                    keterangan TEXT,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (barang_id) REFERENCES barang (id)
                )
            """);

            // ---------------- Transaksi Keluar (header) ----------------
            st.execute("""
                CREATE TABLE transaksi_keluar (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    barang_id INTEGER NOT NULL,
                    no_bukti TEXT,
                    tanggal_buku TEXT NOT NULL,
                    jenis_transaksi TEXT NOT NULL,
                    jumlah REAL NOT NULL,
                    total_beban REAL NOT NULL,
                    keterangan TEXT,
                    created_at TEXT NOT NULL,
                    FOREIGN KEY (barang_id) REFERENCES barang (id)
                )
            """);

            // ---------------- Detail Konsumsi FIFO (link keluar -> batch) ----------------
            st.execute("""
                CREATE TABLE detail_konsumsi_fifo (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    transaksi_keluar_id INTEGER NOT NULL,
                    batch_masuk_id INTEGER NOT NULL,
                    jumlah_diambil REAL NOT NULL,
                    harga_satuan REAL NOT NULL,
                    subtotal REAL NOT NULL,
                    FOREIGN KEY (transaksi_keluar_id) REFERENCES transaksi_keluar (id) ON DELETE CASCADE,
                    FOREIGN KEY (batch_masuk_id) REFERENCES batch_masuk (id)
                )
            """);

            st.execute("CREATE INDEX idx_batch_masuk_barang ON batch_masuk (barang_id, tanggal_buku, id)");
            st.execute("CREATE INDEX idx_keluar_barang ON transaksi_keluar (barang_id, tanggal_buku, id)");
        }
    }

    private void seedDefaultAdmin() throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, nama_lengkap, role, is_active) " +
                "VALUES ('admin', ?, 'Administrator', 'admin', 1)";
        try (var ps = connection.prepareStatement(sql)) {
            ps.setString(1, hashPassword("admin"));
            ps.executeUpdate();
        }
    }

    /**
     * Seed referensi barang awal, dikelompokkan per kategori (ATK, Barang
     * Habis Pakai, Barang Kebersihan, Cetakan/Formulir, Elektronik, Lainnya).
     * Hanya dijalankan sekali saat database pertama kali dibuat; pengguna
     * tetap bebas menambah/mengedit/menonaktifkan lewat menu Referensi Barang.
     */
    private void seedReferensiBarang() throws SQLException {
        String[][] items = {
            // ---- ATK (Alat Tulis Kantor) ----
            {"ATK-001", "Pensil 2B", "Buah", "ATK"},
            {"ATK-002", "Pulpen Standar", "Buah", "ATK"},
            {"ATK-003", "Pulpen Gel", "Buah", "ATK"},
            {"ATK-004", "Penghapus Pensil", "Buah", "ATK"},
            {"ATK-005", "Penggaris 30 cm", "Buah", "ATK"},
            {"ATK-006", "Spidol Whiteboard", "Buah", "ATK"},
            {"ATK-007", "Spidol Permanent", "Buah", "ATK"},
            {"ATK-008", "Stabilo / Highlighter", "Buah", "ATK"},
            {"ATK-009", "Correction Pen (Tipe-X)", "Buah", "ATK"},
            {"ATK-010", "Correction Tape", "Buah", "ATK"},
            {"ATK-011", "Kertas HVS A4 70gr", "Rim", "ATK"},
            {"ATK-012", "Kertas HVS F4 70gr", "Rim", "ATK"},
            {"ATK-013", "Kertas HVS A4 80gr", "Rim", "ATK"},
            {"ATK-014", "Kertas Folio Bergaris", "Rim", "ATK"},
            {"ATK-015", "Amplop Coklat Besar", "Pak", "ATK"},
            {"ATK-016", "Amplop Putih Polos", "Pak", "ATK"},
            {"ATK-017", "Map Plastik", "Buah", "ATK"},
            {"ATK-018", "Map Snelhecter Plastik", "Buah", "ATK"},
            {"ATK-019", "Map Snelhecter Kertas", "Buah", "ATK"},
            {"ATK-020", "Ordner / Map Besar", "Buah", "ATK"},
            {"ATK-021", "Binder Clip Kecil", "Box", "ATK"},
            {"ATK-022", "Binder Clip Besar", "Box", "ATK"},
            {"ATK-023", "Paper Clip", "Box", "ATK"},
            {"ATK-024", "Stapler / Hecter Kecil", "Buah", "ATK"},
            {"ATK-025", "Isi Stapler No. 10", "Box", "ATK"},
            {"ATK-026", "Isi Hecter Besar", "Box", "ATK"},
            {"ATK-027", "Perforator / Pelubang Kertas", "Buah", "ATK"},
            {"ATK-028", "Gunting Kantor", "Buah", "ATK"},
            {"ATK-029", "Cutter", "Buah", "ATK"},
            {"ATK-030", "Lem Kertas (Glue Stick)", "Buah", "ATK"},
            {"ATK-031", "Lem Kertas Cair", "Buah", "ATK"},
            {"ATK-032", "Isolasi Bening (Selotip)", "Buah", "ATK"},
            {"ATK-033", "Double Tape", "Buah", "ATK"},
            {"ATK-034", "Post It / Sticky Notes", "Pak", "ATK"},
            {"ATK-035", "Buku Agenda", "Buah", "ATK"},
            {"ATK-036", "Buku Folio", "Buah", "ATK"},
            {"ATK-037", "Buku Tulis", "Buah", "ATK"},
            {"ATK-038", "Kalkulator", "Buah", "ATK"},
            {"ATK-039", "Pensil Warna (Set)", "Set", "ATK"},
            {"ATK-040", "Karet Gelang", "Pak", "ATK"},

            // ---- Barang Habis Pakai ----
            {"HP-001", "Tinta Printer Hitam", "Botol", "Barang Habis Pakai"},
            {"HP-002", "Tinta Printer Warna", "Botol", "Barang Habis Pakai"},
            {"HP-003", "Toner Printer Laser Hitam", "Buah", "Barang Habis Pakai"},
            {"HP-004", "Toner Printer Laser Warna", "Buah", "Barang Habis Pakai"},
            {"HP-005", "Cartridge Printer Inkjet", "Buah", "Barang Habis Pakai"},
            {"HP-006", "Baterai AA", "Pak", "Barang Habis Pakai"},
            {"HP-007", "Baterai AAA", "Pak", "Barang Habis Pakai"},
            {"HP-008", "Baterai 9V", "Buah", "Barang Habis Pakai"},
            {"HP-009", "Lampu LED", "Buah", "Barang Habis Pakai"},
            {"HP-010", "Kabel Ties (Cable Tie)", "Pak", "Barang Habis Pakai"},
            {"HP-011", "Flashdisk 16GB", "Buah", "Barang Habis Pakai"},
            {"HP-012", "Flashdisk 32GB", "Buah", "Barang Habis Pakai"},
            {"HP-013", "CD / DVD Blank", "Pak", "Barang Habis Pakai"},
            {"HP-014", "Gas Elpiji 3kg", "Tabung", "Barang Habis Pakai"},
            {"HP-015", "Air Mineral Galon", "Galon", "Barang Habis Pakai"},
            {"HP-016", "Tisu Wajah (Facial Tissue)", "Box", "Barang Habis Pakai"},
            {"HP-017", "Materai Rp10.000", "Lembar", "Barang Habis Pakai"},
            {"HP-018", "Kertas Thermal / Struk", "Roll", "Barang Habis Pakai"},

            // ---- Barang Kebersihan ----
            {"KEB-001", "Sapu Lidi", "Buah", "Barang Kebersihan"},
            {"KEB-002", "Sapu Ijuk", "Buah", "Barang Kebersihan"},
            {"KEB-003", "Kain Pel", "Buah", "Barang Kebersihan"},
            {"KEB-004", "Ember Plastik", "Buah", "Barang Kebersihan"},
            {"KEB-005", "Cairan Pembersih Lantai", "Botol", "Barang Kebersihan"},
            {"KEB-006", "Cairan Pembersih Kaca", "Botol", "Barang Kebersihan"},
            {"KEB-007", "Pewangi Ruangan (Air Freshener)", "Botol", "Barang Kebersihan"},
            {"KEB-008", "Sabun Cuci Tangan", "Botol", "Barang Kebersihan"},
            {"KEB-009", "Kantong Plastik Sampah Besar", "Pak", "Barang Kebersihan"},
            {"KEB-010", "Kantong Plastik Sampah Kecil", "Pak", "Barang Kebersihan"},
            {"KEB-011", "Tisu Toilet", "Pak", "Barang Kebersihan"},
            {"KEB-012", "Pengharum Toilet", "Buah", "Barang Kebersihan"},
            {"KEB-013", "Sikat WC", "Buah", "Barang Kebersihan"},
            {"KEB-014", "Cairan Pembersih Toilet", "Botol", "Barang Kebersihan"},
            {"KEB-015", "Lap Pel / Lap Kain", "Buah", "Barang Kebersihan"},
            {"KEB-016", "Lap Meja Microfiber", "Buah", "Barang Kebersihan"},
            {"KEB-017", "Keset Kaki", "Buah", "Barang Kebersihan"},
            {"KEB-018", "Tempat Sampah Plastik", "Buah", "Barang Kebersihan"},
            {"KEB-019", "Cairan Disinfektan", "Botol", "Barang Kebersihan"},
            {"KEB-020", "Hand Sanitizer", "Botol", "Barang Kebersihan"},

            // ---- Cetakan / Formulir ----
            {"CTK-001", "Amplop Dinas Kop Surat", "Pak", "Cetakan/Formulir"},
            {"CTK-002", "Kertas Kop Surat", "Rim", "Cetakan/Formulir"},
            {"CTK-003", "Blanko Kwitansi", "Buku", "Cetakan/Formulir"},
            {"CTK-004", "Buku Tamu", "Buah", "Cetakan/Formulir"},
            {"CTK-005", "Buku Ekspedisi", "Buah", "Cetakan/Formulir"},
            {"CTK-006", "Stempel Dinas", "Buah", "Cetakan/Formulir"},
            {"CTK-007", "Tinta Stempel", "Botol", "Cetakan/Formulir"},
            {"CTK-008", "Bantalan Stempel", "Buah", "Cetakan/Formulir"},

            // ---- Elektronik / Perlengkapan Komputer ----
            {"ELK-001", "Mouse Optik", "Buah", "Elektronik"},
            {"ELK-002", "Keyboard USB", "Buah", "Elektronik"},
            {"ELK-003", "Kabel USB Printer", "Buah", "Elektronik"},
            {"ELK-004", "Kabel HDMI", "Buah", "Elektronik"},
            {"ELK-005", "Stabilizer / UPS Kecil", "Buah", "Elektronik"},
            {"ELK-006", "Headset", "Buah", "Elektronik"},
            {"ELK-007", "Terminal Listrik / Stop Kontak", "Buah", "Elektronik"},

            // ---- Lainnya ----
            {"LAIN-001", "Payung Kantor", "Buah", "Lainnya"},
            {"LAIN-002", "Vas Bunga", "Buah", "Lainnya"},
            {"LAIN-003", "Baterai Jam Dinding", "Buah", "Lainnya"},
            {"LAIN-004", "Gembok", "Buah", "Lainnya"},
        };

        String sql = "INSERT INTO barang (kode_barang, nama_barang, satuan, kategori, is_active) " +
                "VALUES (?, ?, ?, ?, 1)";
        connection.setAutoCommit(false);
        try (var ps = connection.prepareStatement(sql)) {
            for (String[] item : items) {
                ps.setString(1, item[0]);
                ps.setString(2, item[1]);
                ps.setString(3, item[2]);
                ps.setString(4, item[3]);
                ps.addBatch();
            }
            ps.executeBatch();
            connection.commit();
        } finally {
            connection.setAutoCommit(true);
        }
    }

    /** Mengisi katalog referensi barang hanya jika tabel barang masih kosong. */
    private void seedReferensiBarangIfEmpty() throws SQLException {
        try (Statement st = connection.createStatement();
             var rs = st.executeQuery("SELECT COUNT(*) FROM barang")) {
            if (rs.next() && rs.getInt(1) == 0) {
                seedReferensiBarang();
            }
        }
    }

    /** Hash password dengan SHA-256, konsisten dengan versi Flutter. */
    public static String hashPassword(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }

    public static String nowIso() {
        return Instant.now().toString();
    }

    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                connection.close();
            }
        } catch (SQLException ignored) {
        }
    }
}
