package com.example.holiday_management.controller;

import com.example.holiday_management.dao.ClientDAO;
import com.example.holiday_management.dao.EventDAO;
import com.example.holiday_management.model.Event;
import com.example.holiday_management.model.Order;
import com.example.holiday_management.model.User;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.List;

public class OrderDialogController {

    @FXML private ComboBox<String> clientCombo;
    @FXML private ComboBox<String> eventCombo;
    @FXML private DatePicker datePicker;
    @FXML private TextField timeField;
    @FXML private TextField participantsField;
    @FXML private ComboBox<String> statusCombo;

    private Stage dialogStage;
    private Order currentOrder;
    private boolean isSaveClicked = false;

    // Списки для хранения реальных ID
    private List<User> clientsList;
    private List<Event> eventsList;

    @FXML
    public void initialize() {
        statusCombo.setItems(FXCollections.observableArrayList("новый", "подтверждён", "проведён", "отменён"));

        // Загружаем данные из БД для выпадающих списков
        clientsList = ClientDAO.getAllClients();
        eventsList = EventDAO.getAllEvents();

        // Заполняем списки красивыми строками (ID спрятан в начале строки)
        for (User client : clientsList) {
            clientCombo.getItems().add(client.getId() + " - " + client.getFullName() + " (" + client.getEmail() + ")");
        }
        for (Event event : eventsList) {
            eventCombo.getItems().add(event.getId() + " - " + event.getTitle());
        }

        // 1. УМНАЯ МАСКА ДЛЯ ВРЕМЕНИ (авто-двоеточие)
        timeField.textProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) return;
            String digits = newValue.replaceAll("[^\\d]", "");
            if (digits.length() > 4) digits = digits.substring(0, 4);

            StringBuilder sb = new StringBuilder();
            if (digits.length() >= 3) {
                sb.append(digits.substring(0, 2)).append(":").append(digits.substring(2));
            } else {
                sb.append(digits);
            }
            Platform.runLater(() -> {
                timeField.setText(sb.toString());
                timeField.positionCaret(sb.length());
            });
        });

        // 2. ОЧИСТКА УЧАСТНИКОВ (только цифры)
        participantsField.textProperty().addListener((obs, old, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                Platform.runLater(() -> participantsField.setText(newVal.replaceAll("[^\\d]", "")));
            }
        });
    }

    public void setDialogStage(Stage dialogStage) { this.dialogStage = dialogStage; }

    public void setOrder(Order order) {
        this.currentOrder = order;

        if (order != null) {
            for (String item : clientCombo.getItems()) {
                if (item.startsWith(order.getClientId() + " - ")) {
                    clientCombo.setValue(item);
                    break;
                }
            }
            for (String item : eventCombo.getItems()) {
                if (item.startsWith(order.getEventId() + " - ")) {
                    eventCombo.setValue(item);
                    break;
                }
            }

            if (order.getEventDateTime() != null && order.getEventDateTime().contains(" ")) {
                String[] dt = order.getEventDateTime().split(" ");
                datePicker.setValue(LocalDate.parse(dt[0]));
                timeField.setText(dt[1].substring(0, 5));
            }
            statusCombo.setValue(order.getStatus());
            participantsField.setText("10"); // Заглушка

            // --- БИЗНЕС-ЛОГИКА: ЗАЩИТА ИСТОРИИ ---
            if ("проведён".equalsIgnoreCase(order.getStatus()) || "отменён".equalsIgnoreCase(order.getStatus())) {
                // Блокируем основные параметры
                clientCombo.setDisable(true);
                eventCombo.setDisable(true);
                datePicker.setDisable(true);
                timeField.setDisable(true);
                // Оставляем доступными статус (чтобы можно было вернуть) и количество участников
            } else {
                // Если заказ активен - всё можно менять
                clientCombo.setDisable(false);
                eventCombo.setDisable(false);
                datePicker.setDisable(false);
                timeField.setDisable(false);
            }
        }
    }

    public boolean isSaveClicked() { return isSaveClicked; }

    @FXML
    private void handleSave() {
        if (clientCombo.getValue() == null || eventCombo.getValue() == null) {
            showAlert("Ошибка", "Выберите клиента и программу мероприятия!");
            return;
        }
        if (datePicker.getValue() == null || timeField.getText().isEmpty()) {
            showAlert("Ошибка", "Заполните дату и время проведения!");
            return;
        }
        if (participantsField.getText().isEmpty()) {
            showAlert("Ошибка", "Укажите количество участников!");
            return;
        }

        String timeText = timeField.getText();
        if (!timeText.matches("^([01]\\d|2[0-3]):[0-5]\\d$")) {
            showAlert("Ошибка времени", "Введите корректное время в формате ЧЧ:ММ.");
            return;
        }

        try {
            int clientId = Integer.parseInt(clientCombo.getValue().split(" - ")[0]);
            int eventId = Integer.parseInt(eventCombo.getValue().split(" - ")[0]);
            int participants = Integer.parseInt(participantsField.getText());
            String status = statusCombo.getValue();

            // --------------------------------------------------------
            // БИЗНЕС-ЛОГИКА: ПРОВЕРКА СТАТУСОВ И ВРЕМЕНИ
            java.time.LocalDateTime eventDateTime = java.time.LocalDateTime.of(datePicker.getValue(), java.time.LocalTime.parse(timeText));
            java.time.LocalDateTime now = java.time.LocalDateTime.now();

            // 1. Если мероприятие в ПРОШЛОМ, оно не может быть новым или просто подтвержденным
            if (eventDateTime.isBefore(now) && (status.equals("новый") || status.equals("подтверждён"))) {
                showAlert("Нелогичный статус", "Мероприятие уже в прошлом!\nСтатус не может быть 'новый' или 'подтверждён'.\nУкажите 'проведён' или 'отменён'.");
                return;
            }

            // 2. Если мероприятие в БУДУЩЕМ, оно не может быть уже проведенным
            if (eventDateTime.isAfter(now) && status.equals("проведён")) {
                showAlert("Действие запрещено", "Мероприятие еще не наступило!\nНельзя поставить статус 'проведён' авансом.");
                return;
            }
            // --------------------------------------------------------
            // --------------------------------------------------------

            String datetime = datePicker.getValue().toString() + " " + timeText + ":00";
            Integer orderId = (currentOrder != null) ? currentOrder.getId() : null;

            if (com.example.holiday_management.dao.OrderDAO.saveOrder(orderId, clientId, eventId, datetime, participants, status)) {
                isSaveClicked = true;
                dialogStage.close();
            } else {
                showAlert("Ошибка базы данных", "Не удалось сохранить заказ.");
            }
        } catch (Exception e) {
            showAlert("Системная ошибка", "Что-то пошло не так при чтении данных.");
            e.printStackTrace();
        }
    }

    @FXML private void handleCancel() { dialogStage.close(); }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Внимание"); alert.setHeaderText(title); alert.setContentText(content); alert.showAndWait();
    }
}