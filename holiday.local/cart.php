<?php
// cart.php
session_start();
require_once 'db.php';

$success_msg = '';
$error_msg = '';

// ОБРАБОТКА ОФОРМЛЕНИЯ ЗАКАЗА
if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['checkout'])) {
    // Проверка авторизации
    if (!isset($_SESSION['user_id'])) {
        $error_msg = "Для оформления заказа необходимо авторизоваться.";
    } elseif (empty($_SESSION['cart'])) {
        $error_msg = "Ваша корзина пуста.";
    } else {
        $event_datetime = $_POST['event_datetime'];
        $participants = intval($_POST['participants_count']);
        
        // 1. ПРОАКТИВНАЯ ПРОВЕРКА В PHP
        if (empty($event_datetime) || $participants < 1) {
            $error_msg = "Пожалуйста, укажите дату, время и количество гостей.";
        } elseif (strtotime($event_datetime) <= time()) {
            // Если дата переведена в секунды и она меньше текущего времени
            $error_msg = "Нельзя оформить заказ на прошедшее время! Пожалуйста, выберите будущую дату.";
        } else {
            try {
                $pdo->beginTransaction();
                
                // Проходим по всем товарам в корзине и создаем заказы
                foreach ($_SESSION['cart'] as $item) {
                    for ($i = 0; $i < $item['qty']; $i++) {
                        $stmt = $pdo->prepare("
                            INSERT INTO orders (client_id, event_id, event_datetime, participants_count, status) 
                            VALUES (?, ?, ?, ?, 'Новый')
                        ");
                        $stmt->execute([
                            $_SESSION['user_id'], 
                            $item['id'], 
                            $event_datetime, 
                            $participants
                        ]);
                    }
                }
                
              $pdo->commit();
                
                // Очищаем корзину после успешного заказа
                unset($_SESSION['cart']);
                // Убиваем сохраненный Cookie
                if (isset($_SESSION['user_id'])) {
                    setcookie('holiday_cart_' . $_SESSION['user_id'], '', time() - 3600, '/');
                }
                
                $success_msg = "Спасибо за ваш заказ! Наш менеджер свяжется с вами, чтобы обсудить детали.";
            } catch (PDOException $e) {
                $pdo->rollBack();
                // 2. ДРУЖЕЛЮБНАЯ ОШИБКА БАЗЫ ДАННЫХ
                // Ловим ошибку именно твоего триггера/констрейнта check_event_date
                if (strpos($e->getMessage(), 'check_event_date') !== false) {
                    $error_msg = "Ошибка: Дата мероприятия не может быть меньше текущей даты оформления заказа.";
                } else {
                    $error_msg = "Произошла системная ошибка при оформлении заказа. Пожалуйста, проверьте данные.";
                }
            }
        }
    }
}

require_once 'header.php';
?>

<style>
.cart-item {
    background: white;
    border-radius: 12px;
    padding: 20px;
    margin-bottom: 15px;
    box-shadow: var(--shadow);
    display: flex;
    align-items: center;
    gap: 20px;
    border: 1px solid var(--border);
}
.cart-item-img {
    width: 120px;
    height: 120px;
    object-fit: cover;
    border-radius: 10px;
}
.qty-btn {
    background: var(--bg-gray);
    border: none;
    width: 35px;
    height: 35px;
    border-radius: 50%;
    font-weight: bold;
    color: var(--dark);
    transition: 0.3s;
}
.qty-btn:hover { background: var(--primary); color: white; }
.checkout-panel {
    background: white;
    padding: 30px;
    border-radius: 15px;
    box-shadow: var(--shadow);
    position: sticky;
    top: 100px;
}
</style>

<div class="container py-5 mb-5" style="min-height: 60vh;">
    <h2 class="fw-bold mb-4" style="color: var(--dark);">Ваша корзина</h2>

    <?php if ($success_msg): ?>
        <div class="alert alert-success p-5 text-center rounded-4 shadow-sm">
            <i class="fas fa-check-circle fa-4x mb-3" style="color: var(--primary);"></i>
            <h3 class="fw-bold text-dark">Ура! Заказ успешно оформлен.</h3>
            <p class="fs-5 text-muted"><?= $success_msg ?></p>
            <a href="profile.php" class="btn btn-primary btn-lg mt-3 rounded-pill px-5 fw-bold">Перейти в личный кабинет</a>
        </div>
    <?php elseif ($error_msg): ?>
        <div class="alert alert-danger rounded-3 fw-bold"><i class="fas fa-exclamation-triangle me-2"></i><?= $error_msg ?></div>
    <?php endif; ?>

    <?php if (empty($_SESSION['cart']) && !$success_msg): ?>
        <div class="text-center py-5">
            <i class="fas fa-shopping-cart fa-4x text-muted mb-3 opacity-25"></i>
            <h4 class="text-muted">Корзина пока пуста</h4>
            <p class="text-muted">Перейдите в каталог, чтобы выбрать развлекательную программу.</p>
            <a href="catalog.php" class="btn btn-primary rounded-pill mt-3 px-4 fw-bold">В каталог программ</a>
        </div>
    <?php elseif (!$success_msg): ?>
        <div class="row g-4">
            <div class="col-lg-8">
                <div class="d-flex justify-content-between align-items-center mb-3 px-2">
                    <h5 class="fw-bold m-0" style="color: var(--dark);">Выбранные программы</h5>
                    <a href="cart_action.php?action=clear" class="text-danger text-decoration-none small fw-bold" onclick="return confirm('Вы уверены, что хотите полностью очистить корзину?');">
                        <i class="fas fa-trash-alt me-1"></i> Очистить всё
                    </a>
                </div>
                <?php 
                $total_sum = 0;
                foreach ($_SESSION['cart'] as $id => $item): 
                    $subtotal = $item['price'] * $item['qty'];
                    $total_sum += $subtotal;
                    $img = !empty($item['photo_path']) ? 'img/events/'.$item['photo_path'] : 'https://via.placeholder.com/150';
                ?>
                    <div class="cart-item flex-column flex-md-row text-center text-md-start">
                        <img src="<?= $img ?>" alt="<?= htmlspecialchars($item['title']) ?>" class="cart-item-img">
                        
                        <div class="flex-grow-1">
                            <h5 class="fw-bold mb-2 text-dark"><?= htmlspecialchars($item['title']) ?></h5>
                            <p class="text-muted mb-0">Цена: <?= number_format($item['price'], 0, '', ' ') ?> ₽</p>
                        </div>
                        
                        <div class="d-flex align-items-center justify-content-center gap-3">
                            <a href="cart_action.php?action=decrease&id=<?= $id ?>" class="text-decoration-none">
                                <button class="qty-btn"><i class="fas fa-minus"></i></button>
                            </a>
                            <span class="fw-bold fs-5"><?= $item['qty'] ?></span>
                            <a href="cart_action.php?action=increase&id=<?= $id ?>" class="text-decoration-none">
                                <button class="qty-btn"><i class="fas fa-plus"></i></button>
                            </a>
                        </div>
                        
                        <div class="text-md-end ms-md-4" style="min-width: 120px;">
                            <h5 class="fw-bold m-0" style="color: var(--secondary);"><?= number_format($subtotal, 0, '', ' ') ?> ₽</h5>
                            <a href="cart_action.php?action=remove&id=<?= $id ?>" class="text-danger small text-decoration-none mt-2 d-inline-block">
                                <i class="fas fa-trash-alt me-1"></i>Удалить
                            </a>
                        </div>
                    </div>
                <?php endforeach; ?>
            </div>

            <div class="col-lg-4">
                <div class="checkout-panel">
                    <h4 class="fw-bold mb-4 border-bottom pb-3 text-dark">Итого</h4>
                    
                    <div class="d-flex justify-content-between mb-4">
                        <span class="text-muted fs-5">Сумма заказа:</span>
                        <span class="fw-bold fs-3" style="color: var(--primary);"><?= number_format($total_sum, 0, '', ' ') ?> ₽</span>
                    </div>

                    <?php if (isset($_SESSION['user_id'])): ?>
                        <?php 
                            // Генерируем текущую дату и время для атрибута MIN (чтобы заблокировать старые даты)
                            // Формат: YYYY-MM-DDThh:mm
                            $min_datetime = date('Y-m-d\TH:i'); 
                        ?>
                        <form action="cart.php" method="POST">
                            <div class="mb-3">
                                <label class="form-label text-muted fw-bold small">Желаемая дата и время *</label>
                                <input type="datetime-local" name="event_datetime" class="form-control bg-light border-0" min="<?= $min_datetime ?>" required>
                            </div>
                            <div class="mb-4">
                                <label class="form-label text-muted fw-bold small">Количество гостей *</label>
                                <input type="number" name="participants_count" class="form-control bg-light border-0" min="1" placeholder="Например: 15" required>
                            </div>
                            <button type="submit" name="checkout" class="btn btn-success btn-lg w-100 rounded-pill fw-bold shadow-sm py-3">
                                Оформить заказ
                            </button>
                        </form>
                    <?php else: ?>
                        <div class="alert bg-light border-0 text-center rounded-3 p-4">
                            <i class="fas fa-lock fa-2x text-muted mb-3"></i>
                            <h6 class="fw-bold text-dark">Требуется авторизация</h6>
                            <p class="text-muted small mb-3">Только зарегистрированные клиенты могут оформить заказ.</p>
                            <a href="login.php" class="btn btn-primary w-100 rounded-pill mb-2 fw-bold">Войти в аккаунт</a>
                            <a href="register.php" class="text-decoration-none small fw-bold" style="color: var(--secondary);">Создать профиль</a>
                        </div>
                    <?php endif; ?>
                </div>
            </div>
        </div>
    <?php endif; ?>
</div>

<?php require_once 'footer.php'; ?>