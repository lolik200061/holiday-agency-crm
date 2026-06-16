<?php
// register.php
session_start();
require_once 'db.php';

$error = '';
$success = '';

// Если форма отправлена
if ($_SERVER['REQUEST_METHOD'] === 'POST') {
$full_name = trim($_POST['full_name']);
    
    // 1. Сначала вырезаем ВООБЩЕ всё, кроме цифр (даже плюс)
    $clean_phone = preg_replace('/[^0-9]/', '', $_POST['phone']);
    
    // 2. Если номер начинается с 8 и в нем 11 цифр (например, 89435345043), меняем 8 на 7
    if (strlen($clean_phone) === 11 && strpos($clean_phone, '8') === 0) {
        $clean_phone = '7' . substr($clean_phone, 1);
    } 
    // 3. Если ввели просто 10 цифр (например, 9435345043), добавляем 7 спереди
    elseif (strlen($clean_phone) === 10) {
        $clean_phone = '7' . $clean_phone;
    }
    
    // 4. Окончательно клеим плюс спереди
    $phone = '+' . $clean_phone;

    $email = trim($_POST['email']);
    $login = trim($_POST['login']);
    $password = $_POST['password'];
    $password_confirm = $_POST['password_confirm'];

    // Базовая валидация
    // Базовая валидация
    if (empty($full_name) || empty($phone) || empty($email) || empty($login) || empty($password)) {
        $error = 'Пожалуйста, заполните все обязательные поля.';
    } elseif (!preg_match('/^[а-яА-ЯёЁa-zA-Z\s\-]+$/u', $full_name)) {
        // НОВАЯ ПРОВЕРКА ФИО: только буквы, пробелы и дефисы (модификатор 'u' обязателен для кириллицы)
        $error = 'В поле ФИО разрешены только буквы, пробелы и дефисы.';
   } elseif ($password !== $password_confirm) {
        $error = 'Пароли не совпадают.';
    } elseif ($password !== $password_confirm) {
        $error = 'Пароли не совпадают.';
    } elseif (mb_strlen($password) < 8 || mb_strlen($password) > 64) {
        // НОВАЯ ПРОВЕРКА: Пароль должен быть от 8 до 64 символов
        $error = 'Пароль должен содержать от 8 до 64 символов.';
    } elseif (!preg_match('/[A-ZА-ЯЁ]/u', $password) || !preg_match('/[a-zа-яё]/u', $password) || !preg_match('/[0-9]/', $password)) {
    } elseif (!preg_match('/[A-ZА-ЯЁ]/u', $password) || !preg_match('/[a-zа-яё]/u', $password) || !preg_match('/[0-9]/', $password)) {
        // НОВАЯ ПРОВЕРКА: Ищем хотя бы одну большую букву, одну маленькую и одну цифру
        $error = 'Пароль слишком простой! Он должен содержать заглавные и строчные буквы, а также цифры.';
    } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
        $error = 'Пожалуйста, введите корректный Email адрес.';
    } elseif (!preg_match('/^\+7[1-9][0-9]{9}$/', $phone)) {
        // НОВАЯ ПРОВЕРКА: Если номер не похож на настоящий (+7 и 10 цифр, где первая не 0)
        $error = 'Пожалуйста, введите корректный номер телефона.';
    } else {
        try {
            // 1. Проверяем, свободен ли email и логин
            $checkStmt = $pdo->prepare("SELECT id FROM users WHERE email = ? OR login = ?");
            $checkStmt->execute([$email, $login]);
            if ($checkStmt->fetch()) {
                $error = 'Пользователь с таким Email или Логином уже существует.';
            } else {
                // 2. Получаем ID роли "клиент" из таблицы roles
                $roleStmt = $pdo->query("SELECT id FROM roles WHERE name = 'клиент' LIMIT 1");
                $role = $roleStmt->fetch();
                $role_id = $role ? $role['id'] : null;

                // 3. Хэшируем пароль и сохраняем
                $hash = password_hash($password, PASSWORD_DEFAULT);
                
                $insertStmt = $pdo->prepare("INSERT INTO users (full_name, phone, email, login, password_hash, role_id) VALUES (?, ?, ?, ?, ?, ?)");
                $insertStmt->execute([$full_name, $phone, $email, $login, $hash, $role_id]);
                
                $success = 'Регистрация прошла успешно! Теперь вы можете войти.';
            }
        } catch (PDOException $e) {
            $error = 'Ошибка базы данных: ' . $e->getMessage();
        }
    }
}

require_once 'header.php';
?>

<div class="container py-5">
    <div class="row justify-content-center">
        <div class="col-md-6 col-lg-5">
            <div class="card border-0 shadow-lg rounded-4" style="overflow: hidden;">
                <div class="card-body p-5">
                    <div class="text-center mb-4">
                        <img src="img/logotype.png" alt="Logo" style="height: 60px; margin-bottom: 20px;">
                        <h3 class="fw-bold" style="color: var(--dark);">Создать аккаунт</h3>
                        <p class="text-muted">Присоединяйтесь к нам для заказа праздников</p>
                    </div>

                    <?php if ($error): ?>
                        <div class="alert alert-danger rounded-3"><i class="fas fa-exclamation-circle me-2"></i><?= $error ?></div>
                    <?php endif; ?>
                    
                    <?php if ($success): ?>
                        <div class="alert alert-success rounded-3">
                            <i class="fas fa-check-circle me-2"></i><?= $success ?>
                            <br><a href="login.php" class="btn btn-success mt-3 w-100 rounded-pill">Перейти ко входу</a>
                        </div>
                    <?php else: ?>

                 <form action="register.php" method="POST">
   <div class="mb-3">
        <label class="form-label text-muted fw-bold small">ФИО *</label>
        <input type="text" 
               name="full_name" 
               class="form-control bg-light border-0" 
               required 
               pattern="[A-Za-zА-Яа-яЁё\s\-]+" 
               title="Разрешены только буквы, пробелы и дефисы"
               oninput="this.value = this.value.replace(/[0-9]/g, '')"
               value="<?= htmlspecialchars($_POST['full_name'] ?? '') ?>">
    </div>
    
    <div class="row">
        <div class="col-md-6 mb-3">
            <label class="form-label text-muted fw-bold small">Телефон *</label>
            <input type="tel" name="phone" id="phone-mask" class="form-control bg-light border-0" required placeholder="+7 (___) ___-__-__" maxlength="18" value="<?= htmlspecialchars($_POST['phone'] ?? '') ?>">
        </div>
        <div class="col-md-6 mb-3">
            <label class="form-label text-muted fw-bold small">Логин *</label>
            <input type="text" name="login" class="form-control bg-light border-0" required value="<?= htmlspecialchars($_POST['login'] ?? '') ?>">
        </div>
    </div>

    <div class="mb-3">
        <label class="form-label text-muted fw-bold small">Email *</label>
        <input type="email" name="email" class="form-control bg-light border-0" required pattern="[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$" value="<?= htmlspecialchars($_POST['email'] ?? '') ?>">
    </div>

  <div class="row">
    <div class="col-md-6 mb-3">
        <label class="form-label text-muted fw-bold small">Пароль *</label>
        <div class="input-group">
            <input type="password" 
                   id="password"
                   name="password" 
                   class="form-control bg-light border-0" 
                   required 
                   minlength="8" 
                   maxlength="64"
                   pattern="(?=.*\d)(?=.*[a-zа-яё])(?=.*[A-ZА-ЯЁ]).{8,64}" 
                   title="От 8 до 64 символов. Обязательно наличие цифр, строчных и заглавных букв.">
            <button class="btn btn-light border-0 text-muted" type="button" id="togglePassword">
                <i class="fas fa-eye"></i>
            </button>
        </div>
    </div>
    <div class="col-md-6 mb-4">
        <label class="form-label text-muted fw-bold small">Повторите пароль *</label>
        <div class="input-group">
            <input type="password" 
                   id="password_confirm"
                   name="password_confirm" 
                   class="form-control bg-light border-0" 
                   required 
                   minlength="8"
                   maxlength="64">
            <button class="btn btn-light border-0 text-muted" type="button" id="togglePasswordConfirm">
                <i class="fas fa-eye"></i>
            </button>
        </div>
    </div>
</div>
    <button type="submit" class="btn btn-primary btn-lg w-100 rounded-pill fw-bold mb-3 shadow-sm">
        Зарегистрироваться
    </button>

<div class="text-center text-muted mt-3">
    Уже есть аккаунт? <a href="login.php" class="auth-link fw-bold ms-1">Войти</a>
</div>
</form>
                    <?php endif; ?>
                </div>
            </div>
        </div>
    </div>
</div>
<script>
// СКРИПТ ДЛЯ МАСКИ ТЕЛЕФОНА +7 (999) 999-99-99
document.addEventListener("DOMContentLoaded", function () {
    var phoneInput = document.getElementById('phone-mask');
    
    var getInputNumbersValue = function (input) {
        return input.value.replace(/\D/g, '');
    }

    var onPhoneInput = function (e) {
        var input = e.target,
            inputNumbersValue = getInputNumbersValue(input),
            selectionStart = input.selectionStart,
            formattedInputValue = "";

        if (!inputNumbersValue) { return input.value = ""; }

        if (input.value.length != selectionStart) {
            if (e.data && /\D/g.test(e.data)) { input.value = inputNumbersValue; }
            return;
        }

 if (["7", "8", "9"].indexOf(inputNumbersValue[0]) > -1) {
            // Если ввели 9, значит это сразу код оператора (добавляем 7 спереди)
            if (inputNumbersValue[0] == "9") inputNumbersValue = "7" + inputNumbersValue;
            
            // МАГИЯ: Даже если человек нажал 8, мы жестко ставим +7
            var firstSymbols = "+7";
            formattedInputValue = input.value = firstSymbols + " ";
            if (inputNumbersValue.length > 1) { formattedInputValue += '(' + inputNumbersValue.substring(1, 4); }
            if (inputNumbersValue.length >= 5) { formattedInputValue += ') ' + inputNumbersValue.substring(4, 7); }
            if (inputNumbersValue.length >= 8) { formattedInputValue += '-' + inputNumbersValue.substring(7, 9); }
            if (inputNumbersValue.length >= 10) { formattedInputValue += '-' + inputNumbersValue.substring(9, 11); }
        } else {
            // Если ввели 0 или что-то непонятное - удаляем ведущие нули и насильно ставим +7
            inputNumbersValue = "7" + inputNumbersValue.replace(/^0+/, ''); 
            if (inputNumbersValue === "7") {
                return input.value = ""; // Если были только нули, очищаем поле
            }
            
            // Жестко применяем русскую маску даже к странным попыткам ввода
            formattedInputValue = input.value = "+7 ";
            if (inputNumbersValue.length > 1) { formattedInputValue += '(' + inputNumbersValue.substring(1, 4); }
            if (inputNumbersValue.length >= 5) { formattedInputValue += ') ' + inputNumbersValue.substring(4, 7); }
            if (inputNumbersValue.length >= 8) { formattedInputValue += '-' + inputNumbersValue.substring(7, 9); }
            if (inputNumbersValue.length >= 10) { formattedInputValue += '-' + inputNumbersValue.substring(9, 11); }
        }
        input.value = formattedInputValue;
    }

    var onPhoneKeyDown = function (e) {
        var inputValue = e.target.value.replace(/\D/g, '');
        if (e.keyCode == 8 && inputValue.length == 1) { e.target.value = ""; }
    }

    phoneInput.addEventListener('keydown', onPhoneKeyDown);
    phoneInput.addEventListener('input', onPhoneInput, false);
});
// ЛОГИКА ДЛЯ ПЕРЕКЛЮЧЕНИЯ ВИДИМОСТИ ПАРОЛЯ («ГЛАЗОК»)
    function setupPasswordToggle(buttonId, inputId) {
        var toggleBtn = document.getElementById(buttonId);
        var passwordInput = document.getElementById(inputId);

        if (toggleBtn && passwordInput) {
            toggleBtn.addEventListener('click', function () {
                var icon = this.querySelector('i');
                if (passwordInput.type === 'password') {
                    passwordInput.type = 'text';
                    icon.classList.remove('fa-eye');
                    icon.classList.add('fa-eye-slash'); // Меняем иконку на перечеркнутый глаз
                } else {
                    passwordInput.type = 'password';
                    icon.classList.remove('fa-eye-slash');
                    icon.classList.add('fa-eye'); // Возвращаем обычный глаз
                }
            });
        }
    }

    // Инициализируем для обоих полей
    setupPasswordToggle('togglePassword', 'password');
    setupPasswordToggle('togglePasswordConfirm', 'password_confirm');
</script>
<?php require_once 'footer.php'; ?>