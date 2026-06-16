<?php
// reset_password.php
session_start();
require_once 'db.php';

$msg = '';
$msg_type = '';
$show_form = false;
$user_id = null;

// Проверяем токен из ссылки
if (isset($_GET['token'])) {
    $token = $_GET['token'];
    
    // Ищем токен в базе и проверяем, не истек ли срок (1 час)
    $stmt = $pdo->prepare("SELECT id FROM users WHERE reset_token = ? AND reset_expires > NOW()");
    $stmt->execute([$token]);
    $user = $stmt->fetch();
    
    if ($user) {
        $show_form = true;
        $user_id = $user['id'];
    } else {
        $msg = "Ссылка недействительна или устарела. Запросите восстановление заново.";
        $msg_type = "danger";
    }
}

// Обработка формы нового пароля
if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['new_password'])) {
    $token = $_POST['token'];
    $new_password = $_POST['new_password'];
    $confirm_password = $_POST['confirm_password'];
    $user_id = $_POST['user_id'];
    
    if (strlen($new_password) < 6) {
        $msg = "Пароль должен быть минимум 6 символов.";
        $msg_type = "warning";
        $show_form = true;
    } elseif ($new_password !== $confirm_password) {
        $msg = "Пароли не совпадают.";
        $msg_type = "warning";
        $show_form = true;
    } else {
        // Хэшируем новый пароль
        $hash = password_hash($new_password, PASSWORD_DEFAULT);
        
        // Обновляем пароль и УДАЛЯЕМ токен, чтобы ссылку нельзя было использовать дважды
        $update = $pdo->prepare("UPDATE users SET password_hash = ?, reset_token = NULL, reset_expires = NULL WHERE id = ?");
        $update->execute([$hash, $user_id]);
        
        $msg = "Пароль успешно изменен! Теперь вы можете войти.";
        $msg_type = "success";
        $show_form = false;
    }
}

require_once 'header.php';
?>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-md-5">
            <div class="card border-0 shadow-lg rounded-4 p-4">
                <h3 class="text-center fw-bold mb-4">Новый пароль</h3>
                
                <?php if ($msg): ?>
                    <div class="alert alert-<?= $msg_type ?> rounded-3">
                        <?= $msg ?>
                        <?php if ($msg_type === 'success'): ?>
                            <br><a href="login.php" class="btn btn-success btn-sm mt-3 rounded-pill w-100">Перейти ко входу</a>
                        <?php endif; ?>
                    </div>
                <?php endif; ?>

                <?php if ($show_form): ?>
                    <form action="reset_password.php" method="POST">
                        <input type="hidden" name="token" value="<?= htmlspecialchars($token) ?>">
                        <input type="hidden" name="user_id" value="<?= $user_id ?>">
                        
                        <div class="mb-3">
                            <label class="form-label text-muted fw-bold small">Новый пароль</label>
                            <input type="password" name="new_password" class="form-control bg-light border-0 py-2" required minlength="6">
                        </div>
                        <div class="mb-4">
                            <label class="form-label text-muted fw-bold small">Повторите пароль</label>
                            <input type="password" name="confirm_password" class="form-control bg-light border-0 py-2" required minlength="6">
                        </div>
                        <button type="submit" class="btn btn-primary w-100 rounded-pill fw-bold">Сохранить пароль</button>
                    </form>
                <?php endif; ?>
                
                <?php if (!$show_form && $msg_type === 'danger'): ?>
                    <div class="text-center mt-3">
                        <a href="forgot_password.php" class="btn btn-outline-primary rounded-pill">Запросить ссылку заново</a>
                    </div>
                <?php endif; ?>
            </div>
        </div>
    </div>
</div>

<?php require_once 'footer.php'; ?>