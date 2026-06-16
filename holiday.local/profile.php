<?php
// profile.php
session_start();
require_once 'db.php';

// Проверка авторизации
if (!isset($_SESSION['user_id'])) {
    header("Location: login.php");
    exit();
}

$user_id = $_SESSION['user_id'];
$msg = '';
$msg_type = '';

// Показ сообщения об успешном редактировании (из order_handler.php)
if (isset($_GET['msg']) && $_GET['msg'] === 'success') {
    $msg = "Изменения по заказу успешно сохранены!";
    $msg_type = "success";
}

// Обработка обновления профиля
if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['update_profile'])) {
    $full_name = trim($_POST['full_name']);
    $phone = trim($_POST['phone']);
    $email = trim($_POST['email']);

    if (empty($full_name) || empty($phone) || empty($email)) {
        $msg = "Пожалуйста, заполните все поля.";
        $msg_type = "danger";
    } elseif (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
        $msg = "Некорректный Email адрес.";
        $msg_type = "danger";
    } else {
        try {
            $checkStmt = $pdo->prepare("SELECT id FROM users WHERE email = ? AND id != ?");
            $checkStmt->execute([$email, $user_id]);
            
            if ($checkStmt->fetch()) {
                $msg = "Этот Email уже используется другим аккаунтом.";
                $msg_type = "danger";
            } else {
                $updateStmt = $pdo->prepare("UPDATE users SET full_name = ?, phone = ?, email = ? WHERE id = ?");
                $updateStmt->execute([$full_name, $phone, $email, $user_id]);
                
                $_SESSION['user_name'] = $full_name;
                $msg = "Профиль успешно обновлен!";
                $msg_type = "success";
            }
        } catch (PDOException $e) {
            $msg = "Ошибка при сохранении: " . $e->getMessage();
            $msg_type = "danger";
        }
    }
}

// Получаем актуальные данные пользователя
$stmt = $pdo->prepare("SELECT * FROM users WHERE id = ?");
$stmt->execute([$user_id]);
$user = $stmt->fetch();

// Получаем заказы клиента с умной сортировкой по статусу и дате
$ordersStmt = $pdo->prepare("
    SELECT o.id, o.event_datetime, o.participants_count, o.status, 
           e.title, e.price, e.photo_path 
    FROM orders o 
    JOIN events e ON o.event_id = e.id 
    WHERE o.client_id = ? 
    ORDER BY 
        CASE LOWER(o.status)
            WHEN 'новый' THEN 1
            WHEN 'подтверждён' THEN 2
            WHEN 'проведён' THEN 3
            WHEN 'отменён' THEN 4
            ELSE 5
        END ASC,
        o.event_datetime DESC
");
$ordersStmt->execute([$user_id]);
$orders = $ordersStmt->fetchAll();

require_once 'header.php';
?>

<style>
/* Фирменные стили для личного кабинета */
.profile-sidebar {
    background: white;
    border-radius: 15px;
    padding: 30px 20px;
    box-shadow: var(--shadow);
}
.nav-pills .nav-link {
    color: var(--dark);
    font-weight: 600;
    padding: 12px 20px;
    border-radius: 8px;
    margin-bottom: 10px;
    transition: all 0.3s ease;
}
.nav-pills .nav-link:hover:not(.active):not(.logout-link) {
    background: rgba(0, 184, 212, 0.1);
    color: var(--primary-dark);
}
.nav-pills .nav-link.active, .nav-pills .show>.nav-link {
    color: white;
    background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
    box-shadow: 0 4px 15px rgba(0, 184, 212, 0.3);
}
.logout-link {
    color: var(--primary) !important;
    font-weight: bold;
    border: 2px solid transparent;
}
.logout-link:hover {
    background: rgba(0, 184, 212, 0.1);
    color: var(--primary-dark) !important;
    transform: translateX(5px);
}
.profile-content {
    background: white;
    border-radius: 15px;
    padding: 40px;
    box-shadow: var(--shadow);
    min-height: 500px;
}
.order-card {
    border: 1px solid var(--border);
    border-radius: 12px;
    overflow: hidden;
    margin-bottom: 20px;
    transition: 0.3s;
}
.order-card:hover {
    box-shadow: 0 5px 15px rgba(0,0,0,0.08);
    border-color: var(--primary);
}
.order-img {
    width: 100px;
    height: 100px;
    object-fit: cover;
    border-radius: 8px;
}
.avatar-circle {
    width: 80px; 
    height: 80px; 
    background: linear-gradient(135deg, var(--primary) 0%, var(--primary-dark) 100%);
    color: white; 
    font-size: 32px; 
    font-weight: bold; 
    border-radius: 50%; 
    display: flex; 
    align-items: center; 
    justify-content: center; 
    margin: 0 auto 15px;
    box-shadow: 0 5px 15px rgba(0, 184, 212, 0.3);
}
</style>

<div class="container py-5 mb-5">
    <div class="row g-4">
        
        <div class="col-lg-3">
            <div class="profile-sidebar text-center">
                <div class="mb-4">
                    <div class="avatar-circle">
                        <?= mb_substr($user['full_name'], 0, 1) ?>
                    </div>
                    <h5 class="fw-bold m-0" style="color: var(--dark);"><?= htmlspecialchars($user['full_name']) ?></h5>
                    <small class="text-muted">Любимый клиент</small>
                </div>
                
                <div class="nav flex-column nav-pills text-start" id="v-pills-tab" role="tablist" aria-orientation="vertical">
                    <button class="nav-link active" id="v-pills-profile-tab" data-bs-toggle="pill" data-bs-target="#v-pills-profile" type="button" role="tab">
                        <i class="fas fa-user-cog me-2"></i> Мои данные
                    </button>
                    <button class="nav-link" id="v-pills-orders-tab" data-bs-toggle="pill" data-bs-target="#v-pills-orders" type="button" role="tab">
                        <i class="fas fa-shopping-bag me-2"></i> Мои заказы
                    </button>
                    
                    <a href="logout.php" class="nav-link logout-link mt-4">
                        <i class="fas fa-sign-out-alt me-2"></i> Выйти из аккаунта
                    </a>
                </div>
            </div>
        </div>

        <div class="col-lg-9">
            <div class="profile-content">
                <div class="tab-content" id="v-pills-tabContent">
                    
                    <div class="tab-pane fade show active" id="v-pills-profile" role="tabpanel">
                        <h3 class="fw-bold mb-4" style="color: var(--dark);">Личная информация</h3>
                        
                        <?php if ($msg): ?>
                            <div class="alert alert-<?= $msg_type ?> rounded-3"><i class="fas fa-info-circle me-2"></i><?= $msg ?></div>
                        <?php endif; ?>

                        <form action="profile.php" method="POST">
                            <div class="row g-3 mb-4">
                                <div class="col-md-12">
                                    <label class="form-label text-muted fw-bold small">ФИО *</label>
                                    <input type="text" name="full_name" class="form-control form-control-lg bg-light border-0" required value="<?= htmlspecialchars($user['full_name']) ?>">
                                </div>
                                <div class="col-md-6">
                                    <label class="form-label text-muted fw-bold small">Телефон *</label>
                                    <input type="tel" name="phone" id="phone-mask" class="form-control form-control-lg bg-light border-0" required maxlength="18" value="<?= htmlspecialchars($user['phone']) ?>">
                                </div>
                                <div class="col-md-6">
                                    <label class="form-label text-muted fw-bold small">Email *</label>
                                    <input type="email" name="email" class="form-control form-control-lg bg-light border-0" required pattern="[a-z0-9._%+-]+@[a-z0-9.-]+\.[a-z]{2,}$" value="<?= htmlspecialchars($user['email']) ?>">
                                </div>
                                <div class="col-md-12">
                                    <label class="form-label text-muted fw-bold small">Ваш Логин (нельзя изменить)</label>
                                    <input type="text" class="form-control form-control-lg bg-light border-0" disabled value="<?= htmlspecialchars($user['login']) ?>">
                                </div>
                            </div>
                            <button type="submit" name="update_profile" class="btn btn-primary btn-lg rounded-pill px-5 fw-bold shadow-sm">
                                Сохранить изменения
                            </button>
                        </form>
                    </div>

                    <div class="tab-pane fade" id="v-pills-orders" role="tabpanel">
                        <h3 class="fw-bold mb-4" style="color: var(--dark);">История заказов</h3>
                        
                        <?php if (empty($orders)): ?>
                            <div class="text-center py-5">
                                <i class="fas fa-box-open fa-4x text-muted mb-3 opacity-50"></i>
                                <h5 class="text-muted">У вас пока нет оформленных заказов.</h5>
                                <a href="catalog.php" class="btn btn-primary mt-3 rounded-pill fw-bold">Перейти в каталог</a>
                            </div>
                        <?php else: ?>
                            <?php foreach ($orders as $order): ?>
                                <?php 
                                    $status_style = 'background-color: #95a5a6; color: white;';
                                    $status_text = mb_strtolower($order['status']);
                                    
                                    if (str_contains($status_text, 'новый')) {
                                        $status_style = 'background-color: var(--accent); color: white;';
                                    } elseif (str_contains($status_text, 'подтверждён')) {
                                        $status_style = 'background-color: var(--primary); color: white;';
                                    } elseif (str_contains($status_text, 'проведён')) {
                                        $status_style = 'background-color: var(--dark); color: white;';
                                    } elseif (str_contains($status_text, 'отменён')) {
                                        $status_style = 'background-color: var(--secondary); color: white;';
                                    }
                                    
                                    $img = !empty($order['photo_path']) ? 'img/events/'.$order['photo_path'] : 'https://via.placeholder.com/150';
                                ?>
                                <div class="order-card p-3 d-flex flex-column flex-md-row align-items-md-center gap-3">
                                    <img src="<?= $img ?>" alt="Event" class="order-img">
                                    <div class="flex-grow-1">
                                        <h5 class="fw-bold mb-1" style="color: var(--dark);"><?= htmlspecialchars($order['title']) ?></h5>
                                        <p class="text-muted mb-2 small">
                                            <i class="far fa-calendar-alt me-1" style="color: var(--primary);"></i> Дата: <strong><?= date('d.m.Y H:i', strtotime($order['event_datetime'])) ?></strong>
                                            <br><i class="fas fa-users me-1 mt-1" style="color: var(--primary);"></i> Гостей: <?= $order['participants_count'] ?>
                                        </p>
                                    </div>
                                    <div class="text-md-end text-start mt-2 mt-md-0">
                                        <div class="badge px-3 py-2 rounded-pill fs-6 mb-2 shadow-sm" style="<?= $status_style ?>">
                                            <?= htmlspecialchars(mb_strtoupper($order['status'])) ?>
                                        </div>
                                        <br><small class="text-muted">Заказ #<?= $order['id'] ?></small>
                                        
                                        <?php if ($order['status'] === 'Новый'): ?>
                                            <div class="mt-2 d-flex gap-2 justify-content-md-end">
                                                <button class="btn btn-sm btn-outline-primary rounded-pill px-3" 
                                                        onclick="openEditModal(<?= $order['id'] ?>, '<?= $order['event_datetime'] ?>', <?= $order['participants_count'] ?>)">
                                                    <i class="fas fa-edit me-1"></i>Изм.
                                                </button>
                                                <form action="order_handler.php" method="POST" onsubmit="return confirm('Вы уверены, что хотите отменить этот заказ?')">
                                                    <input type="hidden" name="action" value="cancel">
                                                    <input type="hidden" name="order_id" value="<?= $order['id'] ?>">
                                                    <button type="submit" class="btn btn-sm btn-outline-danger rounded-pill px-3">
                                                        <i class="fas fa-times me-1"></i>Отмена
                                                    </button>
                                                </form>
                                            </div>
                                        <?php endif; ?>

                                    </div>
                                </div>
                            <?php endforeach; ?>
                        <?php endif; ?>
                    </div>

                </div>
            </div>
        </div>

    </div>
</div>

<div class="modal fade" id="editOrderModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content rounded-4 border-0 shadow">
            <div class="modal-header border-0 pb-0">
                <h5 class="fw-bold m-0" style="color: var(--dark);">Редактирование заказа</h5>
                <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
            </div>
            <form action="order_handler.php" method="POST">
                <div class="modal-body p-4">
                    <input type="hidden" name="action" value="edit">
                    <input type="hidden" name="order_id" id="edit_order_id">
                    
                    <div class="mb-3">
                        <label class="form-label small fw-bold text-muted">Новая дата и время *</label>
                        <input type="datetime-local" name="event_datetime" id="edit_datetime" class="form-control form-control-lg bg-light border-0" required min="<?= date('Y-m-d\TH:i') ?>">
                    </div>
                    <div class="mb-4">
                        <label class="form-label small fw-bold text-muted">Количество гостей *</label>
                        <input type="number" name="participants_count" id="edit_guests" class="form-control form-control-lg bg-light border-0" min="1" required>
                    </div>
                    <button type="submit" class="btn btn-primary btn-lg w-100 rounded-pill fw-bold shadow-sm">
                        Сохранить изменения
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<script>
// ДОБАВЛЕНА ФУНКЦИЯ ДЛЯ ОТКРЫТИЯ МОДАЛЬНОГО ОКНА
function openEditModal(id, datetime, guests) {
    document.getElementById('edit_order_id').value = id;
    let formattedDate = datetime.substring(0, 16).replace(' ', 'T');
    document.getElementById('edit_datetime').value = formattedDate;
    document.getElementById('edit_guests').value = guests;
    
    var myModal = new bootstrap.Modal(document.getElementById('editOrderModal'));
    myModal.show();
}

document.addEventListener("DOMContentLoaded", function () {
    var phoneInput = document.getElementById('phone-mask');
    var getInputNumbersValue = function (input) { return input.value.replace(/\D/g, ''); }
    var onPhoneInput = function (e) {
        var input = e.target, inputNumbersValue = getInputNumbersValue(input), selectionStart = input.selectionStart, formattedInputValue = "";
        if (!inputNumbersValue) { return input.value = ""; }
        if (input.value.length != selectionStart) {
            if (e.data && /\D/g.test(e.data)) { input.value = inputNumbersValue; }
            return;
        }
        if (["7", "8", "9"].indexOf(inputNumbersValue[0]) > -1) {
            if (inputNumbersValue[0] == "9") inputNumbersValue = "7" + inputNumbersValue;
            var firstSymbols = (inputNumbersValue[0] == "8") ? "8" : "+7";
            formattedInputValue = input.value = firstSymbols + " ";
            if (inputNumbersValue.length > 1) { formattedInputValue += '(' + inputNumbersValue.substring(1, 4); }
            if (inputNumbersValue.length >= 5) { formattedInputValue += ') ' + inputNumbersValue.substring(4, 7); }
            if (inputNumbersValue.length >= 8) { formattedInputValue += '-' + inputNumbersValue.substring(7, 9); }
            if (inputNumbersValue.length >= 10) { formattedInputValue += '-' + inputNumbersValue.substring(9, 11); }
        } else {
            formattedInputValue = '+' + inputNumbersValue.substring(0, 16);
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
</script>

<?php require_once 'footer.php'; ?>