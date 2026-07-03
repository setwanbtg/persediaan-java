package com.persediaan.app.service;

import com.persediaan.app.db.DatabaseHelper;
import com.persediaan.app.model.KartuPersediaanRow;
import com.persediaan.app.model.SaldoBarang;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Service yang mengimplementasikan logika penilaian persediaan metode
 * First In First Out (FIFO), padanan langsung dari fifo_service.dart:
 *  - Setiap transaksi masuk membentuk batch baru dengan harga & jumlah tetap.
 *  - Setiap transaksi keluar mengonsumsi batch-batch yang ada mulai dari
 *    yang PALING LAMA (tanggal_buku paling awal, lalu id) sampai jumlah
 *    yang diminta terpenuhi. Beban (harga pokok keluar) dihitung dari
 *    harga batch yang dikonsumsi, bukan harga rata-rata.
 *
 * Catatan migrasi: kolom uakpb_id (satuan kerja) dihapus dari seluruh
 * transaksi sesuai keputusan migrasi -- aplikasi kini bersifat
 * single-instansi sehingga saldo digabung tanpa pemisahan per satker.
 */
public class FifoService {

    private Connection conn() {
        return DatabaseHelper.getInstance().getConnection();
    }

    /** Mencatat transaksi persediaan MASUK sebagai batch baru. */
    public int recordMasuk(int barangId, String noBukti, LocalDate tanggalBuku, String jenisTransaksi,
                            double jumlah, double hargaSatuan, String keterangan) {
        if (jumlah <= 0) {
            throw new FifoException("Jumlah persediaan masuk harus lebih dari 0.");
        }
        if (hargaSatuan < 0) {
            throw new FifoException("Harga satuan tidak boleh negatif.");
        }

        Connection c = conn();
        validateTanggalBerurutan(c, barangId, tanggalBuku);

        String sql = "INSERT INTO batch_masuk " +
                "(barang_id, no_bukti, tanggal_buku, jenis_transaksi, jumlah, sisa_jumlah, harga_satuan, keterangan, created_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, barangId);
            ps.setString(2, noBukti);
            ps.setString(3, tanggalBuku.toString());
            ps.setString(4, jenisTransaksi);
            ps.setDouble(5, jumlah);
            ps.setDouble(6, jumlah);
            ps.setDouble(7, hargaSatuan);
            ps.setString(8, keterangan);
            ps.setString(9, DatabaseHelper.nowIso());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal menyimpan transaksi masuk: " + e.getMessage(), e);
        }
    }

    /**
     * Mencatat transaksi persediaan KELUAR. Jumlah diminta akan dikonsumsi
     * dari batch-batch tertua (FIFO) secara berurutan. Melempar
     * FifoException jika saldo tidak mencukupi.
     */
    public int recordKeluar(int barangId, String noBukti, LocalDate tanggalBuku, String jenisTransaksi,
                             double jumlah, String keterangan) {
        if (jumlah <= 0) {
            throw new FifoException("Jumlah persediaan keluar harus lebih dari 0.");
        }

        Connection c = conn();
        validateTanggalBerurutan(c, barangId, tanggalBuku);

        try {
            c.setAutoCommit(false);

            // Ambil batch tertua yang masih memiliki sisa, urut FIFO.
            List<int[]> batchIds = new ArrayList<>();
            List<Double> sisaList = new ArrayList<>();
            List<Double> hargaList = new ArrayList<>();
            double totalTersedia = 0;

            String selSql = "SELECT id, sisa_jumlah, harga_satuan FROM batch_masuk " +
                    "WHERE barang_id = ? AND sisa_jumlah > 0 ORDER BY tanggal_buku ASC, id ASC";
            try (PreparedStatement ps = c.prepareStatement(selSql)) {
                ps.setInt(1, barangId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        batchIds.add(new int[]{rs.getInt("id")});
                        double sisa = rs.getDouble("sisa_jumlah");
                        sisaList.add(sisa);
                        hargaList.add(rs.getDouble("harga_satuan"));
                        totalTersedia += sisa;
                    }
                }
            }

            if (totalTersedia < jumlah) {
                c.rollback();
                c.setAutoCommit(true);
                throw new FifoException(String.format(
                        "Saldo persediaan tidak mencukupi. Tersedia: %.2f, diminta: %.2f.",
                        totalTersedia, jumlah));
            }

            double sisaDiminta = jumlah;
            double totalBeban = 0;
            List<double[]> konsumsi = new ArrayList<>(); // [batchId, jumlahDiambil, hargaSatuan, subtotal]

            for (int i = 0; i < batchIds.size() && sisaDiminta > 0; i++) {
                int batchId = batchIds.get(i)[0];
                double sisaBatch = sisaList.get(i);
                double hargaBatch = hargaList.get(i);

                double diambil = sisaBatch <= sisaDiminta ? sisaBatch : sisaDiminta;
                double subtotal = diambil * hargaBatch;

                try (PreparedStatement upd = c.prepareStatement(
                        "UPDATE batch_masuk SET sisa_jumlah = ? WHERE id = ?")) {
                    upd.setDouble(1, sisaBatch - diambil);
                    upd.setInt(2, batchId);
                    upd.executeUpdate();
                }

                konsumsi.add(new double[]{batchId, diambil, hargaBatch, subtotal});
                totalBeban += subtotal;
                sisaDiminta -= diambil;
            }

            int keluarId;
            String insSql = "INSERT INTO transaksi_keluar " +
                    "(barang_id, no_bukti, tanggal_buku, jenis_transaksi, jumlah, total_beban, keterangan, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(insSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, barangId);
                ps.setString(2, noBukti);
                ps.setString(3, tanggalBuku.toString());
                ps.setString(4, jenisTransaksi);
                ps.setDouble(5, jumlah);
                ps.setDouble(6, totalBeban);
                ps.setString(7, keterangan);
                ps.setString(8, DatabaseHelper.nowIso());
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    keys.next();
                    keluarId = keys.getInt(1);
                }
            }

            String detSql = "INSERT INTO detail_konsumsi_fifo " +
                    "(transaksi_keluar_id, batch_masuk_id, jumlah_diambil, harga_satuan, subtotal) " +
                    "VALUES (?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(detSql)) {
                for (double[] k : konsumsi) {
                    ps.setInt(1, keluarId);
                    ps.setInt(2, (int) k[0]);
                    ps.setDouble(3, k[1]);
                    ps.setDouble(4, k[2]);
                    ps.setDouble(5, k[3]);
                    ps.addBatch();
                }
                ps.executeBatch();
            }

            c.commit();
            c.setAutoCommit(true);
            return keluarId;
        } catch (FifoException fe) {
            throw fe;
        } catch (SQLException e) {
            try {
                c.rollback();
                c.setAutoCommit(true);
            } catch (SQLException ignored) {
            }
            throw new RuntimeException("Gagal menyimpan transaksi keluar: " + e.getMessage(), e);
        }
    }

    /**
     * Memastikan perekaman transaksi (masuk maupun keluar) untuk suatu
     * barang dilakukan secara berurutan sesuai tanggal buku, meniru aturan
     * Aplikasi Persediaan asli (tidak boleh menyisipkan transaksi di bawah
     * tanggal buku yang sudah pernah direkam).
     */
    private void validateTanggalBerurutan(Connection c, int barangId, LocalDate tanggalBuku) {
        LocalDate lastDate = null;
        try {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT tanggal_buku FROM batch_masuk WHERE barang_id = ? ORDER BY tanggal_buku DESC, id DESC LIMIT 1")) {
                ps.setInt(1, barangId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        lastDate = LocalDate.parse(rs.getString(1));
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT tanggal_buku FROM transaksi_keluar WHERE barang_id = ? ORDER BY tanggal_buku DESC, id DESC LIMIT 1")) {
                ps.setInt(1, barangId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        LocalDate d = LocalDate.parse(rs.getString(1));
                        if (lastDate == null || d.isAfter(lastDate)) {
                            lastDate = d;
                        }
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal memvalidasi tanggal buku: " + e.getMessage(), e);
        }

        if (lastDate != null && tanggalBuku.isBefore(lastDate)) {
            throw new FifoException(
                    "Tanggal buku tidak boleh lebih kecil dari tanggal buku sebelumnya yang pernah direkam (" +
                            lastDate + ").");
        }
    }

    /**
     * Menghitung saldo persediaan (jumlah & nilai) untuk seluruh barang,
     * berdasarkan sisa_jumlah pada setiap batch yang belum habis.
     */
    public List<SaldoBarang> getSaldoSemuaBarang() {
        String sql = """
                SELECT
                    b.id AS barang_id,
                    b.kode_barang,
                    b.nama_barang,
                    b.satuan,
                    COALESCE(SUM(bm.sisa_jumlah), 0) AS total_jumlah,
                    COALESCE(SUM(bm.sisa_jumlah * bm.harga_satuan), 0) AS total_nilai
                FROM barang b
                LEFT JOIN batch_masuk bm ON bm.barang_id = b.id AND bm.sisa_jumlah > 0
                GROUP BY b.id, b.kode_barang, b.nama_barang, b.satuan
                ORDER BY b.kode_barang
                """;
        List<SaldoBarang> result = new ArrayList<>();
        try (Statement st = conn().createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                result.add(new SaldoBarang(
                        rs.getInt("barang_id"),
                        rs.getString("kode_barang"),
                        rs.getString("nama_barang"),
                        rs.getString("satuan"),
                        rs.getDouble("total_jumlah"),
                        rs.getDouble("total_nilai")
                ));
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil saldo persediaan: " + e.getMessage(), e);
        }
        return result;
    }

    /**
     * Menghasilkan Kartu Persediaan (mutasi kronologis + saldo berjalan)
     * untuk satu kode barang.
     */
    public List<KartuPersediaanRow> getKartuPersediaan(int barangId) {
        List<MutasiEvent> events = new ArrayList<>();
        Connection c = conn();

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM batch_masuk WHERE barang_id = ? ORDER BY tanggal_buku ASC, id ASC")) {
            ps.setInt(1, barangId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(new MutasiEvent(
                            LocalDate.parse(rs.getString("tanggal_buku")),
                            rs.getString("created_at"),
                            true,
                            rs.getString("jenis_transaksi"),
                            rs.getString("no_bukti") != null ? rs.getString("no_bukti") : "-",
                            rs.getDouble("jumlah"),
                            rs.getDouble("harga_satuan"),
                            0
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data masuk: " + e.getMessage(), e);
        }

        try (PreparedStatement ps = c.prepareStatement(
                "SELECT * FROM transaksi_keluar WHERE barang_id = ? ORDER BY tanggal_buku ASC, id ASC")) {
            ps.setInt(1, barangId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(new MutasiEvent(
                            LocalDate.parse(rs.getString("tanggal_buku")),
                            rs.getString("created_at"),
                            false,
                            rs.getString("jenis_transaksi"),
                            rs.getString("no_bukti") != null ? rs.getString("no_bukti") : "-",
                            rs.getDouble("jumlah"),
                            0,
                            rs.getDouble("total_beban")
                    ));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Gagal mengambil data keluar: " + e.getMessage(), e);
        }

        events.sort(Comparator.comparing((MutasiEvent e) -> e.tanggal).thenComparing(e -> e.createdAt));

        double saldoJumlah = 0;
        double saldoNilai = 0;
        List<KartuPersediaanRow> result = new ArrayList<>();

        for (MutasiEvent e : events) {
            if (e.isMasuk) {
                double nilaiMasuk = e.jumlah * e.nilaiPerUnit;
                saldoJumlah += e.jumlah;
                saldoNilai += nilaiMasuk;
                result.add(new KartuPersediaanRow(
                        e.tanggal, e.uraian, e.noBukti,
                        e.jumlah, e.nilaiPerUnit,
                        0, 0,
                        saldoJumlah, saldoNilai
                ));
            } else {
                saldoJumlah -= e.jumlah;
                saldoNilai -= e.nilaiTotal;
                result.add(new KartuPersediaanRow(
                        e.tanggal, e.uraian, e.noBukti,
                        0, 0,
                        e.jumlah, e.nilaiTotal,
                        saldoJumlah, saldoNilai
                ));
            }
        }

        return result;
    }

    private static class MutasiEvent {
        final LocalDate tanggal;
        final String createdAt;
        final boolean isMasuk;
        final String uraian;
        final String noBukti;
        final double jumlah;
        final double nilaiPerUnit;
        final double nilaiTotal;

        MutasiEvent(LocalDate tanggal, String createdAt, boolean isMasuk, String uraian, String noBukti,
                    double jumlah, double nilaiPerUnit, double nilaiTotal) {
            this.tanggal = tanggal;
            this.createdAt = createdAt;
            this.isMasuk = isMasuk;
            this.uraian = uraian;
            this.noBukti = noBukti;
            this.jumlah = jumlah;
            this.nilaiPerUnit = nilaiPerUnit;
            this.nilaiTotal = nilaiTotal;
        }
    }
}
