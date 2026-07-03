package com.persediaan.app.model;

import java.util.List;

/** Jenis transaksi persediaan masuk sesuai istilah Aplikasi Persediaan. */
public final class JenisMasuk {
    public static final String SALDO_AWAL = "Saldo Awal";
    public static final String PEMBELIAN = "Pembelian";
    public static final String TRANSFER_MASUK = "Transfer Masuk";
    public static final String HIBAH_MASUK = "Hibah Masuk";
    public static final String PEROLEHAN_LAINNYA = "Perolehan Lainnya";

    public static final List<String> ALL = List.of(
            SALDO_AWAL, PEMBELIAN, TRANSFER_MASUK, HIBAH_MASUK, PEROLEHAN_LAINNYA
    );

    private JenisMasuk() {
    }
}
