package com.example.holiday_management;

import javafx.animation.PauseTransition;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;

public class MainApp extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;

        // 1. Загрузка иконки
        try {
            // Убедитесь, что файл называется именно logotype.png
            Image applicationIcon = new Image(getClass().getResourceAsStream("/logotype.png"));
            primaryStage.getIcons().add(applicationIcon);
        } catch (Exception e) {
            System.out.println("Ошибка иконки: " + e.getMessage());
        }

        // 2. Инициализация окна авторизации
        showLoginScene();
    }

    public static void showLoginScene() throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("view/login.fxml"));
        Parent root = fxmlLoader.load();

        // 1. Берем точные размеры монитора (как в главном окне)
        javafx.geometry.Rectangle2D screenBounds = javafx.stage.Screen.getPrimary().getVisualBounds();
        double width = screenBounds.getWidth();
        double height = screenBounds.getHeight();

        // 2. Создаем сцену размером с монитор
        Scene scene = new Scene(root, width, height);

        primaryStage.setTitle("Авторизация - Holiday CRM");

        // 3. Блокируем изменение размера, чтобы окно не "дергалось"
        primaryStage.setResizable(false);
// Уменьшаем масштаб всего интерфейса на 15% для маленьких экранов
        if (width < 1400) {
            root.setStyle("-fx-font-size: 11px;");
        }
        primaryStage.setScene(scene);

        // 4. Максимизируем и возвращаем возможность ресайза
        primaryStage.setMaximized(true);
        primaryStage.setResizable(true);

        primaryStage.show();
    }



    public static void showMainScene() throws IOException {
        FXMLLoader fxmlLoader = new FXMLLoader(MainApp.class.getResource("view/main.fxml"));
        Parent root = fxmlLoader.load();

        // 1. Получаем точные размеры твоего монитора (рабочей области без панели задач)
        Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
        double width = screenBounds.getWidth();
        double height = screenBounds.getHeight();

        // 2. ГЛАВНЫЙ СЕКРЕТ: Создаем сцену, которая СРАЗУ равна размеру монитора.
        // Теперь JavaFX не будет пытаться "ужать" окно, так как сцена уже большая.
        Scene scene = new Scene(root, width, height);

        primaryStage.setTitle("Панель управления сотрудника");

        // 3. Временно запрещаем изменение размера, чтобы Windows не дергала рамки
        primaryStage.setResizable(false);

        primaryStage.setScene(scene);

        // 4. Устанавливаем максимизацию и только потом включаем Resizable обратно
        primaryStage.setMaximized(true);
        primaryStage.setResizable(true);

        primaryStage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}