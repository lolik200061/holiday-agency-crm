<?php
// cart_action.php
session_start();
require_once 'db.php';

$action = $_POST['action'] ?? $_GET['action'] ?? 'add';
$event_id = intval($_POST['event_id'] ?? $_GET['id'] ?? 0);
$redirect_url = 'cart.php'; // по умолчанию возвращаемся в корзину

// Инициализируем корзину, если её еще нет
if (!isset($_SESSION['cart'])) {
    $_SESSION['cart'] = [];
}

if ($action === 'add' && $event_id > 0) {
    $stmt = $pdo->prepare("SELECT * FROM events WHERE id = ?");
    $stmt->execute([$event_id]);
    $event = $stmt->fetch();
    
    if ($event) {
        if (isset($_SESSION['cart'][$event_id])) {
            $_SESSION['cart'][$event_id]['qty']++;
        } else {
            $_SESSION['cart'][$event_id] = [
                'id' => $event['id'],
                'title' => $event['title'],
                'price' => $event['price'],
                'photo_path' => $event['photo_path'],
                'qty' => 1
            ];
        }
    }
    $redirect_url = $_SERVER['HTTP_REFERER'] ?? 'catalog.php';
} 
elseif ($action === 'remove' && $event_id > 0) {
    unset($_SESSION['cart'][$event_id]);
} 
elseif ($action === 'decrease' && $event_id > 0) {
    if (isset($_SESSION['cart'][$event_id])) {
        $_SESSION['cart'][$event_id]['qty']--;
        if ($_SESSION['cart'][$event_id]['qty'] <= 0) unset($_SESSION['cart'][$event_id]);
    }
} 
elseif ($action === 'increase' && $event_id > 0) {
    if (isset($_SESSION['cart'][$event_id])) $_SESSION['cart'][$event_id]['qty']++;
} 
elseif ($action === 'clear') {
    unset($_SESSION['cart']); 
}

// === УМНОЕ СОХРАНЕНИЕ КОРЗИНЫ В COOKIE ===
if (isset($_SESSION['user_id'])) {
    $cookie_name = 'holiday_cart_' . $_SESSION['user_id'];
    if (empty($_SESSION['cart'])) {
        setcookie($cookie_name, '', time() - 3600, '/'); // Удаляем куки, если корзина пуста
    } else {
        // Сохраняем в формате JSON на 30 дней
        setcookie($cookie_name, json_encode($_SESSION['cart'], JSON_UNESCAPED_UNICODE), time() + (86400 * 30), '/');
    }
}

header("Location: " . $redirect_url);
exit;