<?php
session_start();

// Перед выходом фиксируем корзину в Cookie, чтобы она точно не потерялась
if (isset($_SESSION['user_id']) && !empty($_SESSION['cart'])) {
    setcookie('holiday_cart_' . $_SESSION['user_id'], json_encode($_SESSION['cart'], JSON_UNESCAPED_UNICODE), time() + (86400 * 30), '/');
}

session_unset();
session_destroy();
header("Location: index.php");
exit();
?>