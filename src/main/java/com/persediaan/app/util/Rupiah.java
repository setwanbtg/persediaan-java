package com.persediaan.app.util;

/** Utilitas format mata uang Rupiah, padanan dari fungsi _formatRupiah pada versi Flutter. */
public final class Rupiah {

    private Rupiah() {
    }

    public static String format(double value) {
        String s = String.format("%.0f", value);
        StringBuilder buf = new StringBuilder();
        int len = s.length();
        for (int i = 0; i < len; i++) {
            int posFromEnd = len - i;
            buf.append(s.charAt(i));
            if (posFromEnd > 1 && posFromEnd % 3 == 1) {
                buf.append('.');
            }
        }
        return "Rp " + buf;
    }
}
