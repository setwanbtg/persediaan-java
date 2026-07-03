package com.persediaan.app.ui;

import com.persediaan.app.model.SaldoBarang;
import com.persediaan.app.service.FifoService;
import com.persediaan.app.util.Rupiah;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.function.BiConsumer;

/** Halaman beranda: ringkasan statistik + daftar saldo persediaan. Padanan dari dashboard_screen.dart. */
public class DashboardView extends VBox {

    private final FifoService fifoService = new FifoService();

    public DashboardView(BiConsumer<Integer, String> onOpenKartu) {
        setSpacing(20);
        setPadding(new Insets(24));

        Label title = new Label("Dashboard");
        title.getStyleClass().add("page-title");

        List<SaldoBarang> data = fifoService.getSaldoSemuaBarang();
        long totalJenis = data.stream().filter(s -> s.getTotalJumlah() > 0).count();
        double totalNilai = data.stream().mapToDouble(SaldoBarang::getTotalNilai).sum();

        HBox statRow = new HBox(16);
        statRow.getChildren().addAll(
                statCard("Jenis Barang Bersaldo", String.valueOf(totalJenis)),
                statCard("Total Nilai Persediaan", Rupiah.format(totalNilai))
        );
        for (var node : statRow.getChildren()) {
            HBox.setHgrow(node, Priority.ALWAYS);
        }

        Label sectionTitle = new Label("Saldo Persediaan Saat Ini");
        sectionTitle.getStyleClass().add("section-title");

        VBox listCard = new VBox();
        listCard.getStyleClass().add("card");

        if (data.isEmpty()) {
            Label empty = new Label("Belum ada data persediaan.");
            empty.getStyleClass().add("muted-text");
            listCard.getChildren().add(empty);
        } else {
            boolean first = true;
            for (SaldoBarang s : data) {
                if (!first) {
                    listCard.getChildren().add(new Separator());
                }
                first = false;
                listCard.getChildren().add(saldoRow(s, onOpenKartu));
            }
        }

        ScrollPane scrollPane = new ScrollPane();
        VBox contentBox = new VBox(20, statRow, sectionTitle, listCard);
        scrollPane.setContent(contentBox);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background-color: transparent;");
        VBox.setVgrow(scrollPane, Priority.ALWAYS);

        getChildren().addAll(title, scrollPane);
    }

    private VBox statCard(String label, String value) {
        VBox box = new VBox(6);
        box.getStyleClass().add("stat-card");
        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("stat-value");
        Label labelLabel = new Label(label);
        labelLabel.getStyleClass().add("stat-label");
        box.getChildren().addAll(valueLabel, labelLabel);
        return box;
    }

    private HBox saldoRow(SaldoBarang s, BiConsumer<Integer, String> onOpenKartu) {
        HBox row = new HBox(12);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 4, 10, 4));
        row.setCursor(javafx.scene.Cursor.HAND);

        VBox textBox = new VBox(2);
        Label nama = new Label(s.getNamaBarang());
        nama.setStyle("-fx-font-weight: 600;");
        Label kode = new Label(s.getKodeBarang() + " \u2022 " + s.getSatuan());
        kode.getStyleClass().add("muted-text");
        textBox.getChildren().addAll(nama, kode);
        HBox.setHgrow(textBox, Priority.ALWAYS);

        VBox trailBox = new VBox(2);
        trailBox.setAlignment(Pos.CENTER_RIGHT);
        Label jumlah = new Label(String.format("%.0f %s", s.getTotalJumlah(), s.getSatuan()));
        jumlah.setStyle("-fx-font-weight: 600;");
        Label nilai = new Label(Rupiah.format(s.getTotalNilai()));
        nilai.getStyleClass().add("muted-text");
        trailBox.getChildren().addAll(jumlah, nilai);

        row.getChildren().addAll(textBox, trailBox);
        row.setOnMouseClicked(e -> onOpenKartu.accept(s.getBarangId(), s.getNamaBarang()));
        return row;
    }
}
