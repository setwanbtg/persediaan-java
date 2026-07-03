package com.persediaan.app.model;

public class Barang {
    private Integer id;
    private String kodeBarang;
    private String namaBarang;
    private String satuan;
    private String kategori;
    private boolean active;

    public Barang() {
    }

    public Barang(Integer id, String kodeBarang, String namaBarang, String satuan, String kategori, boolean active) {
        this.id = id;
        this.kodeBarang = kodeBarang;
        this.namaBarang = namaBarang;
        this.satuan = satuan;
        this.kategori = kategori;
        this.active = active;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }

    public String getKodeBarang() { return kodeBarang; }
    public void setKodeBarang(String kodeBarang) { this.kodeBarang = kodeBarang; }

    public String getNamaBarang() { return namaBarang; }
    public void setNamaBarang(String namaBarang) { this.namaBarang = namaBarang; }

    public String getSatuan() { return satuan; }
    public void setSatuan(String satuan) { this.satuan = satuan; }

    public String getKategori() { return kategori; }
    public void setKategori(String kategori) { this.kategori = kategori; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    /** Label ringkas dipakai pada ComboBox, mis. "ATK001 - Kertas A4". */
    public String toDisplayLabel() {
        return kodeBarang + " - " + namaBarang;
    }

    @Override
    public String toString() {
        return toDisplayLabel();
    }
}
