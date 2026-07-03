package com.persediaan.app.model;

import java.util.List;

/** Jenis transaksi persediaan keluar sesuai istilah Aplikasi Persediaan. */
public final class JenisKeluar {
    public static final String PEMAKAIAN = "Pemakaian";
    public static final String TRANSFER_KELUAR = "Transfer Keluar";
    public static final String HIBAH_KELUAR = "Hibah Keluar";
    public static final String RUSAK_USANG = "Persediaan Rusak/Usang";
    public static final String KOREKSI_KURANG = "Koreksi Kurang";

    public static final List<String> ALL = List.of(
            PEMAKAIAN, TRANSFER_KELUAR, HIBAH_KELUAR, RUSAK_USANG, KOREKSI_KURANG
    );

    private JenisKeluar() {
    }
}
