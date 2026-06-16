package com.example.holiday_management.controller;

import com.example.holiday_management.dao.EventDAO;
import com.example.holiday_management.model.Event;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class EventDialogController {

    @FXML private TextField titleField;
    @FXML private TextField durationField;
    @FXML private TextField priceField;
    @FXML private ComboBox<String> ageCombo;
    @FXML private TextField photoField;
    @FXML private TextArea descArea;

    private Stage dialogStage;
    private Event currentEvent;
    private boolean isSaveClicked = false;

    private File selectedImageFile = null;
    private String oldPhotoName = null;

    @FXML
    public void initialize() {
        ageCombo.setItems(javafx.collections.FXCollections.observableArrayList("0+", "6+", "12+", "16+", "18+"));
        ageCombo.setValue("0+");

        // ЗАЩИТА: Длительность - только целые числа
        durationField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*")) {
                Platform.runLater(() -> durationField.setText(newVal.replaceAll("[^\\d]", "")));
            }
        });

        // ЗАЩИТА: Цена - только цифры и точка (для копеек)
        priceField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && !newVal.matches("\\d*(\\.\\d*)?")) {
                Platform.runLater(() -> priceField.setText(newVal.replaceAll("[^\\d.]", "")));
            }
        });
    }

    public void setDialogStage(Stage dialogStage) { this.dialogStage = dialogStage; }

    public void setEvent(Event event) {
        this.currentEvent = event;
        if (event != null) {
            titleField.setText(event.getTitle());
            durationField.setText(String.valueOf(event.getDuration()));
            priceField.setText(String.valueOf(event.getPrice()));
            ageCombo.setValue(event.getAgeLimit());
            photoField.setText(event.getPhotoPath());
            descArea.setText(event.getDescription());
            oldPhotoName = event.getPhotoPath();
        }
    }

    public boolean isSaveClicked() { return isSaveClicked; }

    @FXML
    private void handleSelectImage() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите фотографию мероприятия");
        fileChooser.getExtensionFilters().addAll(new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg"));
        File file = fileChooser.showOpenDialog(dialogStage);
        if (file != null) {
            selectedImageFile = file;
            photoField.setText(file.getName());
        }
    }

    @FXML
    private void handleSave() {
        String title = titleField.getText().trim();
        String durationText = durationField.getText().trim();
        String priceText = priceField.getText().trim();
        String ageLimit = ageCombo.getValue();
        String desc = descArea.getText().trim();
        String photoNameToSave = photoField.getText();

        // 1. Проверка на пустые поля
        if (title.isEmpty() || durationText.isEmpty() || priceText.isEmpty() || desc.isEmpty()) {
            showAlert("Ошибка заполнения", "Пожалуйста, заполните все обязательные поля (Название, Длительность, Стоимость, Описание).");
            return;
        }

        try {
            int duration = Integer.parseInt(durationText);
            double price = Double.parseDouble(priceText);

            if (duration <= 0 || price < 0) {
                showAlert("Ошибка значений", "Длительность должна быть больше 0, а стоимость не может быть отрицательной.");
                return;
            }

            // ЛОГИКА СОХРАНЕНИЯ ФОТОГРАФИИ (оставлена твоя)
            if (selectedImageFile != null) {
                String targetDirPath = "src/main/resources/events";
                File dir = new File(targetDirPath);
                if (!dir.exists()) dir.mkdirs();
                photoNameToSave = System.currentTimeMillis() + "_" + selectedImageFile.getName(); // Добавлена метка времени для уникальности
                Path targetPath = Paths.get(targetDirPath, photoNameToSave);

                try {
                    if (oldPhotoName != null && !oldPhotoName.isEmpty()) {
                        Path oldPath = Paths.get(targetDirPath, oldPhotoName);
                        Files.deleteIfExists(oldPath);
                    }
                    Files.copy(selectedImageFile.toPath(), targetPath, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException e) {
                    e.printStackTrace();
                    showAlert("Ошибка работы с файлами", "Не удалось сохранить фотографию.");
                    return;
                }
            }

            Integer id = (currentEvent != null) ? currentEvent.getId() : null;

            if (EventDAO.saveEvent(id, title, duration, price, desc, photoNameToSave, ageLimit)) {
                isSaveClicked = true;
                dialogStage.close();
            } else {
                showAlert("Ошибка БД", "Не удалось сохранить мероприятие.");
            }
        } catch (NumberFormatException e) {
            showAlert("Ошибка", "Проверьте правильность ввода чисел в полях Длительность и Стоимость.");
        }
    }

    @FXML
    private void handleCancel() { dialogStage.close(); }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle("Внимание"); alert.setHeaderText(title); alert.setContentText(content); alert.showAndWait();
    }
}