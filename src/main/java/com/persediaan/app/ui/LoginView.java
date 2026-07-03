package com.persediaan.app.ui;

import com.persediaan.app.service.AuthService;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;

/** Layar login, padanan dari login_screen.dart. */
public class LoginView extends BorderPane {

    private final Label errorLabel = new Label();

    public LoginView(Runnable onLoginSuccess) {
        setStyle("-fx-background-color: #F4F6F9;");

        VBox card = new VBox(14);
        card.getStyleClass().add("login-card");
        card.setMaxWidth(380);
        card.setAlignment(Pos.CENTER);

        Label icon = new Label("\uD83D\uDCE6"); // 📦
        icon.setFont(Font.font(40));

        Label title = new Label("Aplikasi Persediaan");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Manajemen Persediaan (Metode FIFO)");
        subtitle.getStyleClass().add("muted-text");

        Label userLabel = new Label("Username");
        userLabel.getStyleClass().add("field-label");
        TextField usernameField = new TextField("admin");
        usernameField.setPrefHeight(38);

        Label passLabel = new Label("Password");
        passLabel.getStyleClass().add("field-label");
        PasswordField passwordField = new PasswordField();
        passwordField.setPrefHeight(38);

        errorLabel.getStyleClass().add("login-error");
        errorLabel.setWrapText(true);
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);

        Button loginButton = new Button("Masuk");
        loginButton.getStyleClass().add("btn-primary");
        loginButton.setMaxWidth(Double.MAX_VALUE);
        loginButton.setDefaultButton(true);
        loginButton.setPrefHeight(40);

        Label hint = new Label("Default: admin / admin");
        hint.getStyleClass().add("muted-text");

        Runnable doLogin = () -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText();
            if (username.isEmpty() || password.isEmpty()) {
                showError("Username dan password wajib diisi.");
                return;
            }
            boolean ok = AuthService.getInstance().login(username, password);
            if (ok) {
                onLoginSuccess.run();
            } else {
                showError("Username atau password salah, atau akun tidak aktif.");
            }
        };

        loginButton.setOnAction(e -> doLogin.run());
        passwordField.setOnAction(e -> doLogin.run());

        VBox usernameBox = new VBox(4, userLabel, usernameField);
        VBox passwordBox = new VBox(4, passLabel, passwordField);

        card.getChildren().addAll(
                icon, title, subtitle,
                new VBox(10, usernameBox, passwordBox),
                errorLabel,
                loginButton,
                hint
        );
        card.setPadding(new Insets(40));

        setCenter(card);
        BorderPane.setAlignment(card, Pos.CENTER);
    }

    private void showError(String message) {
        errorLabel.setText(message);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }
}
