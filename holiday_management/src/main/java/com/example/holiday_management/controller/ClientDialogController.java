package com.example.holiday_management.controller;

import com.example.holiday_management.dao.ClientDAO;
import com.example.holiday_management.model.User;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

public class ClientDialogController {

    @FXML private TextField nameField;
    @FXML private TextField phoneField;
    @FXML private TextField emailField;
    @FXML private TextField loginField;
    @FXML private TextField passwordField;

    private Stage dialogStage;
    private User currentClient;
    private boolean isSaveClicked = false;

    @FXML
    public void initialize() {
        // 1. УМНАЯ МАСКА ДЛЯ ТЕЛЕФОНА
        phoneField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) return;

            String digits = newValue.replaceAll("[^\\d]", "");
            if (digits.startsWith("7") || digits.startsWith("8")) digits = digits.substring(1);
            if (digits.length() > 10) digits = digits.substring(0, 10);

            StringBuilder sb = new StringBuilder("+7");
            if (digits.length() > 0) sb.append(" ").append(digits.substring(0, Math.min(3, digits.length())));
            if (digits.length() > 3) sb.append(" ").append(digits.substring(3, Math.min(6, digits.length())));
            if (digits.length() > 6) sb.append(" ").append(digits.substring(6, Math.min(8, digits.length())));
            if (digits.length() > 8) sb.append(" ").append(digits.substring(8));

            Platform.runLater(() -> {
                phoneField.setText(sb.toString());
                phoneField.positionCaret(sb.length());
            });
        });

        // 2. ОЧИСТКА ЛОГИНА
        loginField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && !newValue.matches("[a-zA-Z0-9_]*")) {
                Platform.runLater(() -> {
                    loginField.setText(newValue.replaceAll("[^a-zA-Z0-9_]", ""));
                    loginField.positionCaret(loginField.getText().length());
                });
            }
        });

        // 3. ОЧИСТКА ФИО
        nameField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue != null && !newValue.matches("[a-zA-Zа-яА-ЯёЁ\\s\\-]*")) {
                Platform.runLater(() -> {
                    nameField.setText(newValue.replaceAll("[^a-zA-Zа-яА-ЯёЁ\\s\\-]", ""));
                    nameField.positionCaret(nameField.getText().length());
                });
            }
        });
    }

    public void setDialogStage(Stage dialogStage) {
        this.dialogStage = dialogStage;
    }

    public void setClient(User client) {
        this.currentClient = client;
        if (client != null) {
            nameField.setText(client.getFullName());
            phoneField.setText(client.getPhone());
            emailField.setText(client.getEmail());
            loginField.setText(client.getLogin());
            passwordField.setPromptText("Оставьте пустым для сохр. старого");
        } else {
            phoneField.setText("+7 ");
            passwordField.setPromptText("Обязательно");
        }
    }

    public boolean isSaveClicked() { return isSaveClicked; }

    @FXML
    private void handleSave() {
        String name = nameField.getText().trim();
        String login = loginField.getText().trim();
        String emailText = emailField.getText().trim();
        String passText = passwordField.getText().trim();
        String phoneText = phoneField.getText();

        if (name.isEmpty() || login.isEmpty() || emailText.isEmpty()) {
            showAlert("Ошибка заполнения", "Все текстовые поля (ФИО, Логин, Email) обязательны для заполнения!");
            return;
        }

        if (phoneText.length() < 16) {
            showAlert("Ошибка телефона", "Введите номер телефона полностью.\nФормат: +7 XXX XXX XX XX");
            return;
        }

        String emailRegex = "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[a-zA-Z]{2,}$";
        if (!emailText.matches(emailRegex)) {
            showAlert("Ошибка Email", "Введите корректный Email адрес (например, ivan@mail.ru).");
            return;
        }

        if (currentClient == null && passText.isEmpty()) {
            showAlert("Ошибка заполнения", "Для нового клиента необходимо обязательно задать пароль!");
            return;
        }

        // --- МАГИЯ BCRYPT: ХЭШИРУЕМ ПАРОЛЬ ---
        String hashedPass = "";
        if (!passText.isEmpty()) {
            hashedPass = org.mindrot.jbcrypt.BCrypt.hashpw(passText, org.mindrot.jbcrypt.BCrypt.gensalt());
        }

        String dbPhone = phoneText.replaceAll("\\s+", "");
        boolean isSuccess;

        if (currentClient == null) {
            // Передаем зашифрованный пароль
            isSuccess = ClientDAO.addClient(name, dbPhone, emailText, login, hashedPass);
        } else {
            // Передаем зашифрованный пароль (или пустую строку)
            isSuccess = ClientDAO.updateClient(currentClient.getId(), name, dbPhone, emailText, login, hashedPass);
        }

        if (isSuccess) {
            isSaveClicked = true;
            dialogStage.close();
        } else {
            showAlert("Ошибка БД", "Не удалось сохранить данные. Возможно, такой Логин или Email уже зарегистрирован в системе.");
        }
    }

    @FXML
    private void handleCancel() { dialogStage.close(); }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}