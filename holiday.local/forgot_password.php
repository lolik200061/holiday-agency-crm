<?php
// forgot_password.php
session_start();
require_once 'db.php';

// Подключаем файлы PHPMailer (убедись, что папка phpmailer лежит рядом с этим файлом)
use PHPMailer\PHPMailer\PHPMailer;
use PHPMailer\PHPMailer\Exception;

require 'phpmailer/Exception.php';
require 'phpmailer/PHPMailer.php';
require 'phpmailer/SMTP.php';

$msg = '';
$msg_type = '';

if ($_SERVER['REQUEST_METHOD'] === 'POST') {
    $email = trim($_POST['email']);
    
    if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
        $msg = "Введите корректный Email.";
        $msg_type = "danger";
    } else {
        // Проверяем, есть ли такой юзер
        $stmt = $pdo->prepare("SELECT id, full_name FROM users WHERE email = ?");
        $stmt->execute([$email]);
        $user = $stmt->fetch();
        
        if ($user) {
            // Генерируем токен
            $token = bin2hex(random_bytes(32));
            $expires = date('Y-m-d H:i:s', strtotime('+1 hour'));
            
            // Записываем токен в БД
            $update = $pdo->prepare("UPDATE users SET reset_token = ?, reset_expires = ? WHERE id = ?");
            $update->execute([$token, $expires, $user['id']]);
            
            // Ссылка для сброса
            $link = "http://" . $_SERVER['HTTP_HOST'] . dirname($_SERVER['PHP_SELF']) . "/reset_password.php?token=" . $token;
            
            // === БЛОК ОТПРАВКИ ПИСЬМА (АНАЛОГ ТВОЕГО JAVA-КОДА) ===
            $mail = new PHPMailer(true);
            try {
                // Настройки SMTP (из твоего примера)
                $mail->isSMTP();
                $mail->Host       = 'smtp.gmail.com';
                $mail->SMTPAuth   = true;
                $mail->Username   = 'arinppcelkina@gmail.com'; // Твоя почта
                $mail->Password   = 'dpqr gtvq gobw iubk';     // Твой App Password
                $mail->SMTPSecure = PHPMailer::ENCRYPTION_STARTTLS; 
                $mail->Port       = 587;
                $mail->CharSet    = 'UTF-8'; // Чтобы русский язык отображался корректно

                // От кого и кому
                $mail->setFrom('arinppcelkina@gmail.com', 'HoliDay - Организация мероприятий');
                $mail->addAddress($email, $user['full_name']);

                // Содержимое письма
                $mail->isHTML(true);
                $mail->Subject = 'Восстановление пароля на сайте HoliDay';
                $mail->Body    = "
                    <h3>Здравствуйте, {$user['full_name']}!</h3>
                    <p>Вы запросили восстановление пароля на сайте агентства мероприятий HoliDay.</p>
                    <p>Для создания нового пароля перейдите по ссылке ниже (ссылка действительна 1 час):</p>
                    <p><a href='{$link}' style='padding: 10px 20px; background-color: #00b8d4; color: white; text-decoration: none; border-radius: 5px;'>Сбросить пароль</a></p>
                    <br>
                    <p><small>Если кнопка не работает, скопируйте эту ссылку в браузер: <br>{$link}</small></p>
                    <p><small>Если вы не запрашивали сброс пароля, просто проигнорируйте это письмо.</small></p>
                ";
                $mail->AltBody = "Для сброса пароля перейдите по ссылке: {$link}"; // Для старых почтовых клиентов

                $mail->send();
                
                $msg = "Инструкции по восстановлению отправлены на ваш Email!";
                $msg_type = "success";
            } catch (Exception $e) {
                // В случае ошибки выводим сообщение от PHPMailer
                $msg = "Ошибка при отправке письма: {$mail->ErrorInfo}";
                $msg_type = "danger";
            }
        } else {
            // В целях безопасности не пишем "Пользователь не найден"
            $msg = "Если этот Email есть в базе, мы отправим на него ссылку для сброса.";
            $msg_type = "info";
        }
    }
}

require_once 'header.php';
?>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-md-5">
            <div class="card border-0 shadow-lg rounded-4 p-4">
                <h3 class="text-center fw-bold mb-3">Восстановление пароля</h3>
                <p class="text-muted text-center mb-4 small">Введите Email, указанный при регистрации. Мы отправим письмо со ссылкой для сброса.</p>
                
                <?php if ($msg): ?>
                    <div class="alert alert-<?= $msg_type ?> rounded-3"><?= $msg ?></div>
                <?php endif; ?>

                <form action="forgot_password.php" method="POST">
                    <div class="mb-4">
                        <label class="form-label text-muted fw-bold small">Ваш Email</label>
                        <input type="email" name="email" class="form-control bg-light border-0 py-2" required>
                    </div>
                    <button type="submit" class="btn btn-primary w-100 rounded-pill fw-bold">Получить ссылку</button>
                  <div class="text-center mt-3">
    <a href="login.php" class="auth-link fw-bold small">Вспомнили пароль? Войти</a>
</div>
                </form>
            </div>
        </div>
    </div>
</div>

<?php require_once 'footer.php'; ?>