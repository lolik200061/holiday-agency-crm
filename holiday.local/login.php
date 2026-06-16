<?php
// login.php
session_start();
require_once 'db.php';

// Если уже авторизован, кидаем в профиль
if (isset($_SESSION['user_id'])) {
    header("Location: profile.php");
    exit();
}

$error = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $login = trim($_POST['login']);
    $password = $_POST['password'];

    if (empty($login) || empty($password)) {
        $error = 'Введите логин и пароль.';
    } else {
        try {
            // Получаем пользователя вместе с названием его роли
            $stmt = $pdo->prepare("
                SELECT u.*, r.name as role_name 
                FROM users u 
                JOIN roles r ON u.role_id = r.id 
                WHERE u.login = ?
            ");
            $stmt->execute([$login]);
            $user = $stmt->fetch();

            // === УМНАЯ ПРОВЕРКА ПАРОЛЯ ===
            $isPasswordValid = false;

            if ($user) {
                if (password_verify($password, $user['password_hash'])) {
                    // Если пароль уже зашифрован (новые клиенты)
                    $isPasswordValid = true;
                } elseif ($user['password_hash'] === $password) {
                    // Если пароль в базе лежит как простой текст (старые клиенты)
                    $isPasswordValid = true;
                    // Сразу автоматически шифруем его для будущей безопасности!
                    $newHash = password_hash($password, PASSWORD_DEFAULT);
                    $updateStmt = $pdo->prepare("UPDATE users SET password_hash = ? WHERE id = ?");
                    $updateStmt->execute([$newHash, $user['id']]);
                }
            }

            if ($isPasswordValid) {
                // Блокируем персонал
                if (mb_strtolower($user['role_name']) !== 'клиент') {
                    $error = 'Доступ запрещен. Сайт предназначен только для клиентов. Для персонала используйте десктоп-приложение.';
                } 
                elseif ($user['is_blocked']) {
                    $error = 'Ваш аккаунт заблокирован. Обратитесь к администратору.';
                } else {
              // Сохраняем сессию
                    $_SESSION['user_id'] = $user['id'];
                    $_SESSION['user_name'] = $user['full_name'];
                    $_SESSION['user_role'] = $user['role_name'];
                    
                    // === СТРОГОЕ ВОССТАНОВЛЕНИЕ КОРЗИНЫ АВТОРИЗОВАННОГО ПОЛЬЗОВАТЕЛЯ ===
                    // 1. Полностью удаляем то, что пользователь накликал, будучи "гостем"
                    unset($_SESSION['cart']); 
                    
                    // 2. Ищем сохраненную корзину именно этого аккаунта
                    $cookie_name = 'holiday_cart_' . $user['id'];
                    if (isset($_COOKIE[$cookie_name])) {
                        $saved_cart = json_decode($_COOKIE[$cookie_name], true);
                        // Если нашли — загружаем её
                        if (is_array($saved_cart) && !empty($saved_cart)) {
                            $_SESSION['cart'] = $saved_cart;
                        }
                    }

                    header("Location: catalog.php");
                    exit();
                }
            } else {
                $error = 'Неверный логин или пароль.';
            }
        } catch (PDOException $e) {
            $error = 'Ошибка базы данных: ' . $e->getMessage();
        } // <--- Вот этот блок catch и скобки потерялись!
    }
}

require_once 'header.php';
?>

<div class="container py-5 mb-5">
    <div class="row justify-content-center">
        <div class="col-md-5 col-lg-4">
            <div class="card border-0 shadow-lg rounded-4">
                <div class="card-body p-5">
                    <div class="text-center mb-4">
                        <img src="img/logotype.png" alt="Logo" style="height: 60px; margin-bottom: 20px;">
                        <h3 class="fw-bold" style="color: var(--dark);">С возвращением!</h3>
                        <p class="text-muted">Авторизуйтесь для оформления заказа</p>
                    </div>

                    <?php if ($error): ?>
                        <div class="alert alert-danger rounded-3"><i class="fas fa-exclamation-circle me-2"></i><?= $error ?></div>
                    <?php endif; ?>

                    <form action="login.php" method="POST">
                        <div class="mb-3">
                            <label class="form-label text-muted fw-bold small">Логин</label>
                            <div class="input-group">
                                <span class="input-group-text bg-light border-0"><i class="fas fa-user text-muted"></i></span>
                                <input type="text" name="login" class="form-control bg-light border-0" required value="<?= htmlspecialchars($_POST['login'] ?? '') ?>">
                            </div>
                        </div>

                        <div class="mb-4">
                            <label class="form-label text-muted fw-bold small">Пароль</label>
                            <div class="input-group">
                                <span class="input-group-text bg-light border-0"><i class="fas fa-lock text-muted"></i></span>
                                <input type="password" name="password" class="form-control bg-light border-0" required>
                            </div>
                        </div>

                        <button type="submit" class="btn btn-primary btn-lg w-100 rounded-pill fw-bold mb-3 shadow-sm">
                            Войти в аккаунт
                        </button>
                        <div class="text-center mt-3 mb-2">
    <a href="forgot_password.php" class="auth-link-pink fw-bold small">Забыли пароль?</a>
</div>

                        <div class="text-center text-muted">
                            Вы у нас впервые? <a href="register.php" style="color: var(--secondary); font-weight: bold; text-decoration: none;">Создать аккаунт</a>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    </div>
</div>

<?php require_once 'footer.php'; ?>