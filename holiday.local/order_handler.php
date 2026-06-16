<?php
// order_handler.php
session_start();
require_once 'db.php';

// Проверка авторизации
if (!isset($_SESSION['user_id'])) {
    header("Location: login.php");
    exit;
}

$user_id = $_SESSION['user_id'];
$action = $_POST['action'] ?? '';
$order_id = intval($_POST['order_id'] ?? 0);

if (!$order_id) {
    header("Location: profile.php");
    exit;
}

try {
    // 1. Проверяем, принадлежит ли заказ пользователю и его текущий статус
    $stmt = $pdo->prepare("SELECT status FROM orders WHERE id = ? AND client_id = ?");
    $stmt->execute([$order_id, $user_id]);
    $order = $stmt->fetch();

    if (!$order) {
        die("Заказ не найден.");
    }

    if ($order['status'] !== 'Новый') {
        die("Этот заказ уже в обработке, его нельзя изменить самостоятельно. Свяжитесь с менеджером.");
    }

    // 2. Выполняем действия
    if ($action === 'cancel') {
        // Отмена заказа
        $update = $pdo->prepare("UPDATE orders SET status = 'Отменён' WHERE id = ?");
        $update->execute([$order_id]);
    } 
    elseif ($action === 'edit') {
        // Редактирование даты и количества гостей
        $new_date = $_POST['event_datetime'];
        $new_guests = intval($_POST['participants_count']);

        if (strtotime($new_date) <= time()) {
            die("Нельзя выбрать прошедшую дату.");
        }

        if ($new_guests < 1) {
            die("Количество гостей должно быть больше 0.");
        }

        $update = $pdo->prepare("UPDATE orders SET event_datetime = ?, participants_count = ? WHERE id = ?");
        $update->execute([$new_date, $new_guests, $order_id]);
    }

    header("Location: profile.php?msg=success");
} catch (PDOException $e) {
    die("Ошибка БД: " . $e->getMessage());
}