package com.persediaan.app.ui;

import com.persediaan.app.model.Barang;
import com.persediaan.app.service.ReferensiRepository;
import com.persediaan.app.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.Optional;

/** Layar CRUD Referensi Barang, padanan dari barang_screen.dart. */
public class BarangView extends VBox {

    private final ReferensiRepository repo = new ReferensiRepository();
    private final TableView<Barang> table = new TableView<>();
    private final ObservableList<Barang> items = FXCollections.observableArrayList();
    private final TextField searchField = new TextField();

    public BarangView() {
        setSpacing(16);
        setPadding(new Insets(24));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Referensi Barang");
        title.getStyleClass().add("page-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button addBtn = new Button("+ Tambah Barang");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openForm(null));
        header.getChildren().addAll(title, spacer, addBtn);

        searchField.setPromptText("Cari kode / nama barang...");
        searchField.setPrefWidth(320);
        searchField.textProperty().addListener((obs, old, val) -> table.setItems(filtered(val)));

        buildTable();

        VBox tableCard = new VBox(table);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        getChildren().addAll(header, searchField, tableCard);
        reload();
    }

    private void buildTable() {
        TableColumn<Barang, String> kodeCol = new TableColumn<>("Kode");
        kodeCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getKodeBarang()));
        kodeCol.setPrefWidth(120);

        TableColumn<Barang, String> namaCol = new TableColumn<>("Nama Barang");
        namaCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getNamaBarang()));
        namaCol.setPrefWidth(260);

        TableColumn<Barang, String> satuanCol = new TableColumn<>("Satuan");
        satuanCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getSatuan()));
        satuanCol.setPrefWidth(100);

        TableColumn<Barang, String> kategoriCol = new TableColumn<>("Kategori");
        kategoriCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().getKategori() == null ? "-" : c.getValue().getKategori()));
        kategoriCol.setPrefWidth(150);

        TableColumn<Barang, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().isActive() ? "Aktif" : "Nonaktif"));
        statusCol.setPrefWidth(90);

        TableColumn<Barang, Void> actionCol = new TableColumn<>("Aksi");
        actionCol.setPrefWidth(160);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button deleteBtn = new Button("Hapus");
            private final HBox box = new HBox(8, editBtn, deleteBtn);

            {
                editBtn.getStyleClass().add("btn-secondary");
                deleteBtn.getStyleClass().add("btn-danger");
                editBtn.setOnAction(e -> openForm(getTableView().getItems().get(getIndex())));
                deleteBtn.setOnAction(e -> deleteBarang(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : box);
            }
        });

        table.getColumns().setAll(java.util.List.of(kodeCol, namaCol, satuanCol, kategoriCol, statusCol, actionCol));
        table.setPlaceholder(new Label("Belum ada data barang."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private ObservableList<Barang> filtered(String query) {
        if (query == null || query.isBlank()) return items;
        String q = query.toLowerCase();
        ObservableList<Barang> out = FXCollections.observableArrayList();
        for (Barang b : items) {
            if (b.getKodeBarang().toLowerCase().contains(q) || b.getNamaBarang().toLowerCase().contains(q)) {
                out.add(b);
            }
        }
        return out;
    }

    private void reload() {
        items.setAll(repo.getAllBarang());
        table.setItems(filtered(searchField.getText()));
    }

    private void deleteBarang(Barang b) {
        boolean confirm = AlertUtil.confirm("Hapus Barang",
                "Hapus kode barang \"" + b.getKodeBarang() + " - " + b.getNamaBarang() + "\"?");
        if (!confirm) return;

        boolean ok = repo.deleteBarangIfUnused(b.getId());
        if (!ok) {
            AlertUtil.error("Tidak dapat dihapus: barang ini sudah memiliki riwayat transaksi.");
        } else {
            reload();
        }
    }

    private void openForm(Barang existing) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(existing == null ? "Tambah Barang" : "Edit Barang");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());

        ButtonType saveButtonType = new ButtonType("Simpan", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(16));

        TextField kodeField = new TextField(existing != null ? existing.getKodeBarang() : "");
        TextField namaField = new TextField(existing != null ? existing.getNamaBarang() : "");
        TextField satuanField = new TextField(existing != null ? existing.getSatuan() : "");
        TextField kategoriField = new TextField(existing != null && existing.getKategori() != null ? existing.getKategori() : "");
        CheckBox activeCheck = new CheckBox("Aktif");
        activeCheck.setSelected(existing == null || existing.isActive());

        grid.addRow(0, new Label("Kode Barang"), kodeField);
        grid.addRow(1, new Label("Nama Barang"), namaField);
        grid.addRow(2, new Label("Satuan (mis. Pcs, Rim, Box)"), satuanField);
        grid.addRow(3, new Label("Kategori (opsional)"), kategoriField);
        grid.addRow(4, new Label(""), activeCheck);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveButtonType) {
            if (kodeField.getText().isBlank() || namaField.getText().isBlank() || satuanField.getText().isBlank()) {
                AlertUtil.error("Kode barang, nama barang, dan satuan wajib diisi.");
                return;
            }
            Barang b = new Barang(
                    existing != null ? existing.getId() : null,
                    kodeField.getText().trim(),
                    namaField.getText().trim(),
                    satuanField.getText().trim(),
                    kategoriField.getText().trim().isEmpty() ? null : kategoriField.getText().trim(),
                    activeCheck.isSelected()
            );
            try {
                if (existing == null) {
                    repo.addBarang(b);
                } else {
                    repo.updateBarang(b);
                }
                reload();
            } catch (RuntimeException ex) {
                AlertUtil.error("Gagal menyimpan: kode barang mungkin sudah dipakai.");
            }
        }
    }
}
