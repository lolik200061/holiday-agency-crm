<?php
// Запускаем сессию, если она еще не запущена
if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

// Подсчет количества программ в корзине
$cart_count = 0;
if (isset($_SESSION['cart']) && is_array($_SESSION['cart'])) {
    foreach ($_SESSION['cart'] as $item) {
        $cart_count += isset($item['qty']) ? $item['qty'] : 1;
    }
}
?>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>HoliDay - Организация праздников</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" href="css/style.css">
    <link rel="preconnect" href="https://fonts.googleapis.com">
<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
<link href="https://fonts.googleapis.com/css2?family=Montserrat:wght@500;700;800&family=Nunito:wght@400;600;700&display=swap" rel="stylesheet">
<link rel="icon" href="img/logotype.png" type="image/png">
<link rel="apple-touch-icon" href="img/logotype.png">
</head>
<body class="bg-light">
<header class="navbar navbar-expand-lg navbar-light bg-white" style="position: sticky; top: 0; z-index: 1020; box-shadow: 0 2px 10px rgba(0,0,0,0.05); padding: 15px 0;">
    <div class="container">
        
        <a href="index.php" class="navbar-brand logo d-flex align-items-center" style="text-decoration: none; padding: 0;">
            <img src="img/logotype.png" alt="HoliDay Logo" style="height: 80px; width: auto; object-fit: contain;">
        </a>
        
        <button class="navbar-toggler border-0 shadow-none" type="button" data-bs-toggle="collapse" data-bs-target="#navbarContent" aria-controls="navbarContent" aria-expanded="false" aria-label="Переключатель навигации">
            <span class="navbar-toggler-icon"></span>
        </button>

        <div class="collapse navbar-collapse justify-content-end" id="navbarContent">
            <ul class="navbar-nav nav-links d-flex gap-lg-4 align-items-lg-center m-0 p-0 text-center text-lg-start mt-4 mt-lg-0" style="list-style: none;">
                <li class="nav-item mb-2 mb-lg-0">
                    <a class="nav-link fw-bold" href="index.php" style="color: var(--dark);">Главная</a>
                </li>
                <li class="nav-item mb-2 mb-lg-0">
                    <a href="catalog.php" class="nav-link" style="color: var(--dark); font-weight: 600; transition: 0.3s;">Каталог</a>
                </li>
                <li class="nav-item mb-2 mb-lg-0">
                    <a href="index.php#about" class="nav-link" style="color: var(--dark); font-weight: 600; transition: 0.3s;">О нас</a>
                </li>
                <li class="nav-item mb-4 mb-lg-0">
                    <a href="index.php#contacts" class="nav-link" style="color: var(--dark); font-weight: 600; transition: 0.3s;">Контакты</a>
                </li>
                
                <li class="nav-item mb-3 mb-lg-0">
                    <a href="cart.php" class="btn btn-success position-relative w-100 w-lg-auto" style="border-radius: 6px; padding: 8px 20px;">
                        <i class="fas fa-shopping-cart me-1"></i> Корзина
                        <?php if($cart_count > 0): ?>
                            <span class="position-absolute top-0 start-100 translate-middle badge rounded-pill" style="background: var(--accent);">
                                <?= $cart_count ?>
                            </span>
                        <?php endif; ?>
                    </a>
                </li>
                
                <?php if(isset($_SESSION['user_id'])): ?>
                    <li class="nav-item">
                        <a href="profile.php" class="btn btn-primary w-100 w-lg-auto" style="border-radius: 6px; padding: 8px 20px;">
                            <i class="fas fa-user me-1"></i> Кабинет
                        </a>
                    </li>
                <?php else: ?>
                    <li class="nav-item">
                        <a href="login.php" class="btn btn-outline-primary w-100 w-lg-auto" style="border-radius: 6px; padding: 8px 20px; font-weight: bold; border-width: 2px;">
                            <i class="fas fa-sign-in-alt me-1"></i> Вход
                        </a>
                    </li>
                <?php endif; ?>
            </ul>
        </div>
        
    </div>
</header>