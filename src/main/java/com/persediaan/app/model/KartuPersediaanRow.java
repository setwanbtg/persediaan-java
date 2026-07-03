package com.persediaan.app.model;

import java.time.LocalDate;

/**
 * Baris kartu persediaan (gabungan mutasi masuk & keluar per barang,
 * diurutkan kronologis dengan saldo berjalan).
 */
public class KartuPersediaanRow {
    private final LocalDate tanggal;
    private final String uraian;
    private final String noBukti;
    private final double masukJumlah;
    private final double masukHarga;
    private final double keluarJumlah;
    private final double keluarBeban;
    private final double saldoJumlah;
    private final double saldoNilai;

    public KartuPersediaanRow(LocalDate tanggal, String uraian, String noBukti,
                               double masukJumlah, double masukHarga,
                               double keluarJumlah, double keluarBeban,
                               double saldoJumlah, double saldoNilai) {
        this.tanggal = tanggal;
        this.uraian = uraian;
        this.noBukti = noBukti;
        this.masukJumlah = masukJumlah;
        this.masukHarga = masukHarga;
        this.keluarJumlah = keluarJumlah;
        this.keluarBeban = keluarBeban;
        this.saldoJumlah = saldoJumlah;
        this.saldoNilai = saldoNilai;
    }

    public LocalDate getTanggal() { return tanggal; }
    public String getUraian() { return uraian; }
    public String getNoBukti() { return noBukti; }
    public double getMasukJumlah() { return masukJumlah; }
    public double getMasukHarga() { return masukHarga; }
    public double getKeluarJumlah() { return keluarJumlah; }
    public double getKeluarBeban() { return keluarBeban; }
    public double getSaldoJumlah() { return saldoJumlah; }
    public double getSaldoNilai() { return saldoNilai; }
}
