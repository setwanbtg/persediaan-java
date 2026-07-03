package com.persediaan.app.ui;

import com.persediaan.app.model.AppUser;
import com.persediaan.app.service.AuthService;
import com.persediaan.app.util.AlertUtil;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.List;
import java.util.Optional;

/** Menu Administrasi > Manajemen User (khusus admin). Melengkapi stub yang ada pada versi Flutter asli. */
public class UserManagementView extends VBox {

    private final AuthService auth = AuthService.getInstance();
    private final TableView<AppUser> table = new TableView<>();

    public UserManagementView() {
        setSpacing(16);
        setPadding(new Insets(24));

        HBox header = new HBox(12);
        header.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("Manajemen User");
        title.getStyleClass().add("page-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        Button addBtn = new Button("+ Tambah User");
        addBtn.getStyleClass().add("btn-primary");
        addBtn.setOnAction(e -> openAddForm());
        header.getChildren().addAll(title, spacer, addBtn);

        buildTable();
        VBox tableCard = new VBox(table);
        tableCard.getStyleClass().add("card");
        VBox.setVgrow(table, Priority.ALWAYS);
        VBox.setVgrow(tableCard, Priority.ALWAYS);

        getChildren().addAll(header, tableCard);
        reload();
    }

    private void buildTable() {
        TableColumn<AppUser, String> userCol = new TableColumn<>("Username");
        userCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getUsername()));
        userCol.setPrefWidth(150);

        TableColumn<AppUser, String> namaCol = new TableColumn<>("Nama Lengkap");
        namaCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getNamaLengkap()));
        namaCol.setPrefWidth(220);

        TableColumn<AppUser, String> roleCol = new TableColumn<>("Role");
        roleCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(c.getValue().getRole()));
        roleCol.setPrefWidth(100);

        TableColumn<AppUser, String> statusCol = new TableColumn<>("Status");
        statusCol.setCellValueFactory(c -> new javafx.beans.property.SimpleStringProperty(
                c.getValue().isActive() ? "Aktif" : "Nonaktif"));
        statusCol.setPrefWidth(90);

        TableColumn<AppUser, Void> actionCol = new TableColumn<>("Aksi");
        actionCol.setPrefWidth(260);
        actionCol.setCellFactory(col -> new TableCell<>() {
            private final Button toggleBtn = new Button();
            private final Button resetBtn = new Button("Reset Password");
            private final HBox box = new HBox(8, toggleBtn, resetBtn);

            {
                resetBtn.getStyleClass().add("btn-secondary");
                resetBtn.setOnAction(e -> resetPassword(getTableView().getItems().get(getIndex())));
                toggleBtn.setOnAction(e -> {
                    AppUser u = getTableView().getItems().get(getIndex());
                    auth.setActive(u.getId(), !u.isActive());
                    reload();
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    AppUser u = getTableView().getItems().get(getIndex());
                    toggleBtn.setText(u.isActive() ? "Nonaktifkan" : "Aktifkan");
                    toggleBtn.getStyleClass().setAll(u.isActive() ? "btn-danger" : "btn-secondary");
                    setGraphic(box);
                }
            }
        });

        table.getColumns().setAll(List.of(userCol, namaCol, roleCol, statusCol, actionCol));
        table.setPlaceholder(new Label("Belum ada data user."));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
    }

    private void reload() {
        table.setItems(FXCollections.observableArrayList(auth.getAllUsers()));
    }

    private void resetPassword(AppUser u) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Reset Password - " + u.getUsername());
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
        ButtonType okType = new ButtonType("Simpan", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(okType, ButtonType.CANCEL);

        PasswordField newPass = new PasswordField();
        newPass.setPromptText("Password baru");
        VBox box = new VBox(10, new Label("Password baru untuk " + u.getNamaLengkap()), newPass);
        box.setPadding(new Insets(16));
        dialog.getDialogPane().setContent(box);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == okType) {
            if (newPass.getText().isBlank()) {
                AlertUtil.error("Password tidak boleh kosong.");
                return;
            }
            auth.resetPassword(u.getId(), newPass.getText());
            AlertUtil.info("Password berhasil direset.");
        }
    }

    private void openAddForm() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Tambah User");
        dialog.getDialogPane().getStylesheets().add(getClass().getResource("/css/app.css").toExternalForm());
        ButtonType saveType = new ButtonType("Simpan", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(16));

        TextField usernameField = new TextField();
        TextField namaField = new TextField();
        PasswordField passField = new PasswordField();
        ComboBox<String> roleBox = new ComboBox<>(FXCollections.observableArrayList("operator", "admin"));
        roleBox.setValue("operator");

        grid.addRow(0, new Label("Username"), usernameField);
        grid.addRow(1, new Label("Nama Lengkap"), namaField);
        grid.addRow(2, new Label("Password"), passField);
        grid.addRow(3, new Label("Role"), roleBox);

        dialog.getDialogPane().setContent(grid);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == saveType) {
            if (usernameField.getText().isBlank() || namaField.getText().isBlank() || passField.getText().isBlank()) {
                AlertUtil.error("Semua field wajib diisi.");
                return;
            }
            try {
                auth.createUser(usernameField.getText().trim(), passField.getText(), namaField.getText().trim(), roleBox.getValue());
                reload();
            } catch (RuntimeException ex) {
                AlertUtil.error("Gagal menambah user: username mungkin sudah dipakai.");
            }
        }
    }
}
