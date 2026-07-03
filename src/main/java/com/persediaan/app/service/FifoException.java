package com.persediaan.app.service;

/**
 * Exception khusus untuk pelanggaran aturan bisnis persediaan
 * (mis. stok tidak cukup, tanggal buku mundur, dsb).
 */
public class FifoException extends RuntimeException {
    public FifoException(String message) {
        super(message);
    }
}
