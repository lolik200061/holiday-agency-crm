<?php
// index.php

// 0. ВАЖНО: Стартуем сессию до любого другого кода!
if (session_status() === PHP_SESSION_NONE) {
    session_start();
}

require_once 'db.php'; 

// 1. ОБРАБОТКА ФОРМЫ ОТЗЫВОВ
$feedback_msg = "";
$feedback_type = "";

if ($_SERVER['REQUEST_METHOD'] === 'POST' && isset($_POST['send_feedback'])) {
    // Строгая проверка: только авторизованные!
    if (!isset($_SESSION['user_id'])) {
        $feedback_msg = "Только авторизованные пользователи могут оставлять отзывы.";
        $feedback_type = "warning";
    } else {
        $message = trim($_POST['message']);
        $client_id = $_SESSION['user_id'];
        
        if (!empty($message)) {
            try {
                // Вставляем только client_id и текст сообщения
                $stmt = $pdo->prepare("INSERT INTO feedback (client_id, message_text, is_processed) VALUES (:client_id, :msg, false)");
                $stmt->execute(['client_id' => $client_id, 'msg' => $message]);
                
                $feedback_msg = "Ваше сообщение успешно отправлено! Администратор ответит вам на Email, указанный при регистрации.";
                $feedback_type = "success";
            } catch (PDOException $e) {
                $feedback_msg = "Ошибка БД: " . $e->getMessage();
                $feedback_type = "danger";
            }
        } else {
            $feedback_msg = "Пожалуйста, напишите текст сообщения.";
            $feedback_type = "danger";
        }
    }
}


// 2. ВЫЧИСЛЕНИЕ ТОП-3 ПОПУЛЯРНЫХ ПРОГРАММ (ХИТЫ СЕЗОНА)
try {
    $topEventsStmt = $pdo->query("
        SELECT e.id, e.title, e.description, e.photo_path, COUNT(o.id) as total_orders
        FROM events e
        LEFT JOIN orders o ON e.id = o.event_id AND o.status != 'отменён'
        GROUP BY e.id, e.title, e.description, e.photo_path
        ORDER BY total_orders DESC
        LIMIT 3
    ");
    $topEvents = $topEventsStmt->fetchAll();
} catch (PDOException $e) {
    die("Ошибка загрузки популярных программ: " . $e->getMessage());
}

// ПОДКЛЮЧАЕМ ШАПКУ
require_once 'header.php';
?>

<style>
/* Специфичные стили для главной страницы */
#main { padding: 0 !important; }
.hero-carousel .carousel-item {
    height: 80vh;
    min-height: 500px;
    background-size: cover;
    background-position: center;
}
.hero-overlay {
    position: absolute;
    top: 0; bottom: 0; left: 0; right: 0;
    background: rgba(44, 62, 80, 0.7); /* Чуть затемнили для лучшей читаемости */
    display: flex;
    align-items: center;
}
.featured-area {
    background: rgba(255, 255, 255, 0.1);
    backdrop-filter: blur(10px);
    padding: 40px;
    border-radius: 15px;
    border: 1px solid rgba(255,255,255,0.2);
    color: white;
}
.featured-area span {
    background: var(--secondary); /* Заменили на фирменный розовый */
    color: white;
    padding: 5px 15px;
    border-radius: 20px;
    font-weight: bold;
    font-size: 14px;
    text-transform: uppercase;
    margin-bottom: 15px;
    display: inline-block;
    box-shadow: 0 4px 10px rgba(227, 0, 123, 0.4);
}
.featured-area h3 { font-size: 42px; font-weight: 700; margin-bottom: 15px; }
.featured-area p { font-size: 18px; margin-bottom: 25px; line-height: 1.6; }

.hover-card { transition: all 0.3s ease; cursor: pointer; border: 1px solid #eee; }
.hover-card:hover {
    transform: translateY(-5px);
    box-shadow: 0 15px 35px rgba(0,0,0,0.1) !important;
    border-color: var(--primary) !important;
}
.hover-card:hover .text-primary { color: var(--primary-dark) !important; }
.counter-number { font-size: 48px; color: var(--primary) !important; }
</style>

<section id="main">
    <div id="heroCarousel" class="carousel slide hero-carousel" data-bs-ride="carousel">
        
        <div class="carousel-indicators">
            <?php foreach($topEvents as $index => $event): ?>
                <button type="button" data-bs-target="#heroCarousel" data-bs-slide-to="<?= $index ?>" class="<?= $index === 0 ? 'active' : '' ?>"></button>
            <?php endforeach; ?>
        </div>

        <div class="carousel-inner">
            <?php foreach($topEvents as $index => $event): ?>
                <?php 
                    $active = $index === 0 ? 'active' : ''; 
                    // Проверяем фото, если нет - ставим красивую заглушку
                    $img = !empty($event['photo_path']) ? 'img/events/'.$event['photo_path'] : 'https://images.unsplash.com/photo-1519225421980-715cb0215aed?auto=format&fit=crop&w=1920&q=80';
                    // Обрезаем длинное описание для баннера
                    $shortDesc = mb_strimwidth(htmlspecialchars($event['description']), 0, 180, '...');
                ?>
                <div class="carousel-item <?= $active ?>" style="background-image: url('<?= $img ?>');">
                    <div class="hero-overlay">
                        <div class="container">
                            <div class="row">
                                <div class="col-lg-7">
                                    <div class="featured-area">
                                        <span>Хит сезона 🔥</span>
                                        <h3><?= htmlspecialchars($event['title']) ?></h3>
                                        <p><?= $shortDesc ?></p>
                                        <a href="catalog.php?show_id=<?= $event['id'] ?>" class="btn btn-primary btn-lg rounded-pill px-4 fw-bold btn-shine">
                                            Подробнее о программе <i class="fas fa-arrow-right ms-2"></i>
                                        </a>
                                    </div>
                                </div>
                            </div>
                        </div>
                    </div>
                </div>
            <?php endforeach; ?>
        </div>
        
        <button class="carousel-control-prev" type="button" data-bs-target="#heroCarousel" data-bs-slide="prev">
            <span class="carousel-control-prev-icon" aria-hidden="true"></span>
        </button>
        <button class="carousel-control-next" type="button" data-bs-target="#heroCarousel" data-bs-slide="next">
            <span class="carousel-control-next-icon" aria-hidden="true"></span>
        </button>
    </div>
</section>

<section class="py-5 mt-5" id="about">
    <div class="container">
        <div class="row align-items-center g-5">
            <div class="col-md-6">
                <img src="img/about.jpg" alt="Организация мероприятий" class="img-fluid rounded-4 shadow-lg float-anim">
            </div>
            <div class="col-md-6">
                <h2 class="mb-4 fw-bold display-5">О нас</h2>
                <p class="lead text-muted">
                    Мы - команда профессионалов, которая превращает ваши мечты об идеальном мероприятии в реальность. 
                    С 2015 года мы организуем незабываемые события, которые дарят радость и остаются в памяти навсегда.
                </p>
                <p class="text-muted">
                    Наш подход основан на глубоком понимании потребностей клиентов, внимании к деталям и креативном 
                    решении задач. Мы берем на себя все организационные вопросы, чтобы вы могли полностью погрузиться 
                    в атмосферу праздника.
                </p>
                <div class="row mt-5">
                    <div class="col-4 text-center border-end">
                        <h3 class="counter-number fw-bold">8+</h3>
                        <p class="text-muted mb-0">лет опыта</p>
                    </div>
                    <div class="col-4 text-center border-end">
                        <h3 class="counter-number fw-bold">200+</h3>
                        <p class="text-muted mb-0">мероприятий</p>
                    </div>
                    <div class="col-4 text-center">
                        <h3 class="counter-number fw-bold">98%</h3>
                        <p class="text-muted mb-0">довольных клиентов</p>
                    </div>
                </div>
            </div>
        </div>
    </div>
</section>

<section class="py-5 bg-white" id="advantages">
    <div class="container py-4">
        <div class="text-center mb-5">
            <h2 class="display-5 fw-bold text-dark mb-3">Почему выбирают нас</h2>
            <p class="lead text-muted">Комплексный подход к организации вашего идеального мероприятия</p>
        </div>
        
        <div class="row g-4">
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 reveal delay-1 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-check-circle fa-3x"></i></div>
                        <h5 class="card-title fw-bold">Под ключ</h5>
                        <p class="card-text text-muted">Полный цикл организации: от идеи до реализации. Вы получаете готовое мероприятие без лишних хлопот.</p>
                    </div>
                </div>
            </div>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 reveal delay-1 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-bolt fa-3x"></i></div>
                        <h5 class="card-title fw-bold">Экономим время</h5>
                        <p class="card-text text-muted">Организуем любое мероприятие за 7-14 дней. Быстрый подбор площадки и подрядчиков.</p>
                    </div>
                </div>
            </div>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 reveal delay-1 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-coins fa-3x"></i></div>
                        <h5 class="card-title fw-bold">Прозрачный бюджет</h5>
                        <p class="card-text text-muted">Фиксированная стоимость без скрытых платежей. Детальная смета перед началом работ.</p>
                    </div>
                </div>
            </div>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 reveal delay-1 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-id-badge fa-3x"></i></div>
                        <h5 class="card-title fw-bold">Персональный менеджер</h5>
                        <p class="card-text text-muted">Выделенный специалист сопровождает ваш проект на всех этапах и всегда на связи.</p>
                    </div>
                </div>
            </div>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 reveal delay-1 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-award fa-3x"></i></div>
                        <h5 class="card-title fw-bold">Опыт 8+ лет</h5>
                        <p class="card-text text-muted">Более 200 успешных мероприятий разного масштаба. Знаем все подводные камни.</p>
                    </div>
                </div>
            </div>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 reveal delay-1 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-magic fa-3x"></i></div>
                        <h5 class="card-title fw-bold">Креативные решения</h5>
                        <p class="card-text text-muted">Уникальные сценарии и нестандартные подходы. Ваше мероприятие будет незабываемым.</p>
                    </div>
                </div>
            </div>
        </div>
    </div>
</section>

<section class="py-5 bg-light" id="reviews">
    <div class="container py-4">
        <div class="text-center mb-5">
            <h2 class="display-5 fw-bold">Отзывы наших клиентов</h2>
            <p class="lead text-muted">Что говорят о нас те, кто уже доверил нам свой праздник</p>
        </div>
        <div class="row g-4">
            <div class="col-md-4">
                <div class="card reveal delay-1 border-0 shadow-sm p-4 h-100 rounded-4" style="border-top: 5px solid var(--secondary) !important;">
                    <i class="fas fa-quote-left fa-2x text-muted opacity-25 mb-3"></i>
                    <p class="fs-6 text-muted mb-4">Огромное спасибо команде за организацию детского дня рождения! Все было на высшем уровне - от оформления до развлекательной программы. Дети в восторге!</p>
                    <h6 class="fw-bold mb-1">Мария Иванова</h6>
                    <small class="text-muted d-block mb-2">11 сентября 2025</small>
                    <div class="text-warning"><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i></div>
                </div>
            </div>
            <div class="col-md-4">
                <div class="card reveal delay-1 border-0 shadow-sm p-4 h-100 rounded-4" style="border-top: 5px solid var(--primary) !important;">
                    <i class="fas fa-quote-left fa-2x text-muted opacity-25 mb-3"></i>
                    <p class="fs-6 text-muted mb-4">Заказывали корпоратив на 50 человек. Все прошло идеально! Отдельное спасибо за креативный сценарий и внимательное отношение к каждой детали.</p>
                    <h6 class="fw-bold mb-1">Александр Петров</h6>
                    <small class="text-muted d-block mb-2">5 октября 2025</small>
                    <div class="text-warning"><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i></div>
                </div>
            </div>
            <div class="col-md-4">
                <div class="card reveal delay-1 border-0 shadow-sm p-4 h-100 rounded-4" style="border-top: 5px solid var(--secondary) !important;">
                    <i class="fas fa-quote-left fa-2x text-muted opacity-25 mb-3"></i>
                    <p class="fs-6 text-muted mb-4">Свадьба мечты! Все именно так, как мы и хотели. Профессионализм команды на каждом этапе - от планирования до реализации. Рекомендуем всем!</p>
                    <h6 class="fw-bold mb-1">Анна и Дмитрий</h6>
                    <small class="text-muted d-block mb-2">28 августа 2025</small>
                    <div class="text-warning"><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i><i class="fas fa-star"></i></div>
                </div>
            </div>
        </div>
    </div>
</section>

<section class="py-5 bg-white mb-5" id="contacts">
    <div class="container py-4">
        <div class="text-center mb-5">
            <h2 class="display-5 fw-bold text-dark mb-3">Контакты</h2>
            <p class="lead text-muted">Свяжитесь с нами любым удобным способом</p>
        </div>
        
        <div class="row g-4 mb-5">
            <div class="col-md-4">
                <div class="card h-100 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-phone-alt fa-2x"></i></div>
                        <h5 class="card-title fw-bold">Телефон</h5>
                        <p class="card-text"><a href="tel:+79991234567" class="text-decoration-none text-dark fw-semibold fs-5">+7 (999) 123-45-67</a></p>
                        <small class="text-muted">Бесплатный звонок по России</small>
                    </div>
                </div>
            </div>
            
            <div class="col-md-4">
                <div class="card h-100 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-map-marker-alt fa-2x"></i></div>
                        <h5 class="card-title fw-bold">Адрес</h5>
                        <p class="card-text text-dark fw-semibold mb-1">г. Нижний Новгород, ул. Праздничная, д. 15</p>
                        <small class="text-muted">Пн-Вс: 09:00 - 20:00</small>
                    </div>
                </div>
            </div>
            
            <div class="col-md-4">
                <div class="card h-100 border-0 shadow-sm hover-card rounded-4">
                    <div class="card-body text-center p-4">
                        <div class="text-primary mb-3"><i class="fas fa-envelope fa-2x"></i></div>
                        <h5 class="card-title fw-bold">Почта</h5>
                        <p class="card-text"><a href="mailto:info@holiday.ru" class="text-decoration-none text-dark fw-semibold">info@holiday.ru</a></p>
                        <small class="text-muted">Ответим в течение 30 минут</small>
                    </div>
                </div>
            </div>
        </div>

        <div class="row g-5">
            <div class="col-lg-6">
                <div class="card border-0 shadow-sm rounded-4 overflow-hidden h-100">
                    <div class="card-body p-0 h-100">
                        <div class="ratio ratio-4x3 h-100">
                            <iframe src="https://maps.google.com/maps?q=Нижний%20Новгород,%20ул.%20Праздничная,%2015&t=&z=14&ie=UTF8&iwloc=&output=embed" style="border:0;" allowfullscreen="" loading="lazy" referrerpolicy="no-referrer-when-downgrade"></iframe>
                        </div>
                    </div>
                </div>
            </div>

            <div class="col-lg-6">
                <div class="card border-0 shadow-sm rounded-4 h-100">
                    <div class="card-body p-5">
                        <h3 class="card-title text-center mb-4 fw-bold">Напишите нам</h3>
                        
                        <?php if(!empty($feedback_msg)): ?>
                            <div class="alert alert-<?= $feedback_type ?> alert-dismissible fade show rounded-3" role="alert">
                                <?= $feedback_msg ?>
                                <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Close"></button>
                            </div>
                        <?php endif; ?>
                        
                        <?php if (isset($_SESSION['user_id'])): ?>
                            <div class="alert bg-light border-0 mb-4 rounded-3 text-muted small">
                                <i class="fas fa-user-circle me-2" style="color: var(--primary);"></i> 
                                Вы авторизованы как <strong><?= htmlspecialchars($_SESSION['user_name'] ?? 'Клиент') ?></strong>. Ваши данные будут прикреплены к сообщению автоматически.
                            </div>
                            
                            <form action="index.php#contacts" method="POST" class="needs-validation">
                                <div class="mb-4">
                                    <label for="message" class="form-label fw-semibold text-muted">Ваше сообщение, вопрос или отзыв *</label>
                                    <textarea class="form-control form-control-lg bg-light border-0" id="message" name="message" rows="5" required placeholder="Напишите всё, что вы думаете о наших мероприятиях..."></textarea>
                                </div>
                                <button type="submit" name="send_feedback" class="btn btn-primary btn-lg w-100 rounded-pill fw-bold py-3 shadow-sm">
                                    Отправить сообщение <i class="fas fa-paper-plane ms-2"></i>
                                </button>
                            </form>
                            
                        <?php else: ?>
                            <div class="text-center py-4">
                                <i class="fas fa-lock fa-3x text-muted mb-3 opacity-25"></i>
                                <h5 class="fw-bold text-dark">Требуется авторизация</h5>
                                <p class="text-muted mb-4 small">Чтобы отправить нам сообщение или оставить отзыв, пожалуйста, войдите в свой личный профиль.</p>
                                <a href="login.php" class="btn btn-primary rounded-pill px-5 py-2 fw-bold mb-2">Войти в аккаунт</a>
                                <br>
                                <a href="register.php" class="text-decoration-none small fw-bold" style="color: var(--secondary);">Создать профиль</a>
                            </div>
                        <?php endif; ?>
                        
                    </div>
                </div>
            </div>
</section>

<?php
// ПОДКЛЮЧАЕМ ПОДВАЛ
require_once 'footer.php';
?>