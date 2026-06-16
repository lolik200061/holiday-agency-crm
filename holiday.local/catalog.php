<?php
// catalog.php
session_start();
require_once 'db.php';

try {
    // Получаем все мероприятия
    $stmt = $pdo->query("SELECT * FROM events ORDER BY id DESC");
    $events = $stmt->fetchAll();

    // Получаем уникальные возрастные ограничения для фильтра
    $ageStmt = $pdo->query("SELECT DISTINCT age_limit FROM events ORDER BY age_limit");
    $ages = $ageStmt->fetchAll(PDO::FETCH_COLUMN);

    // Получаем максимальную и минимальную цену
    $priceStmt = $pdo->query("SELECT MIN(price) as min_p, MAX(price) as max_p FROM events");
    $priceRange = $priceStmt->fetch();
    $minPrice = $priceRange['min_p'] ?? 0;
    $maxPrice = $priceRange['max_p'] ?? 100000;

    // Получаем уникальную длительность
    $durStmt = $pdo->query("SELECT DISTINCT duration_minutes FROM events ORDER BY duration_minutes");
    $durations = $durStmt->fetchAll(PDO::FETCH_COLUMN);

} catch (PDOException $e) {
    die("Ошибка БД: " . $e->getMessage());
}
// 1. ПОДКЛЮЧАЕМ ШАПКУ
require_once 'header.php';
?>
<!DOCTYPE html>
<html lang="ru">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Каталог программ - HoliDay</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
    <link rel="stylesheet" href="css/style.css">
    <style>
        .filters-panel {
            background: white;
            padding: 25px;
            border-radius: 12px;
            box-shadow: var(--shadow);
            margin-bottom: 30px;
        }
        .event-card {
            background: white;
            border-radius: 12px;
            overflow: hidden;
            box-shadow: var(--shadow);
            transition: 0.3s;
            height: 100%;
            display: flex;
            flex-direction: column;
        }
        .event-card:hover {
            transform: translateY(-5px);
            box-shadow: 0 15px 35px rgba(0,0,0,0.1);
        }
        .event-img {
            width: 100%;
            height: 200px;
            object-fit: cover;
        }
        .event-body {
            padding: 20px;
            flex-grow: 1;
            display: flex;
            flex-direction: column;
        }
        .event-tags {
            margin-bottom: 10px;
        }
        .badge-custom {
            background: var(--primary);
            color: white;
            padding: 5px 10px;
            border-radius: 20px;
            font-size: 12px;
            font-weight: bold;
        }
        .event-price {
            font-size: 22px;
            font-weight: bold;
            color: var(--dark);
            margin-top: auto;
            padding-top: 15px;
        }
        .btn-outline-custom {
            border: 2px solid var(--primary);
            color: var(--primary);
            border-radius: 50px;
            font-weight: bold;
            transition: 0.3s;
        }
        .btn-outline-custom:hover {
            background: var(--primary);
            color: white;
        }
    </style>
</head>
<body class="bg-light">


<div class="container py-5">
    <h1 class="mb-4 text-center">Каталог мероприятий</h1>

    <div class="filters-panel">
        <div class="row g-3">
            <div class="col-12 mb-2">
                <div class="input-group input-group-lg shadow-sm">
                    <span class="input-group-text bg-white border-end-0 text-primary"><i class="fas fa-search"></i></span>
                    <input type="text" id="search-title" class="form-control border-start-0 ps-0" placeholder="Поиск мероприятий по названию...">
                </div>
            </div>

            <div class="col-md-3">
                <label class="form-label fw-bold">Возраст</label>
                <select id="filter-age" class="form-select">
                    <option value="all">Любой возраст</option>
                    <?php foreach($ages as $age): ?>
                        <option value="<?= htmlspecialchars($age) ?>"><?= htmlspecialchars($age) ?></option>
                    <?php endforeach; ?>
                </select>
            </div>

            <div class="col-md-3">
                <label class="form-label fw-bold">Длительность</label>
                <select id="filter-duration" class="form-select">
                    <option value="all">Любая длительность</option>
                    <?php foreach($durations as $dur): ?>
                        <option value="<?= htmlspecialchars($dur) ?>"><?= htmlspecialchars($dur) ?> мин.</option>
                    <?php endforeach; ?>
                </select>
            </div>

            <div class="col-md-3">
                <label class="form-label fw-bold">Цена до: <span id="price-val"><?= $maxPrice ?></span> руб.</label>
                <input type="range" class="form-range" id="filter-price" min="<?= $minPrice ?>" max="<?= $maxPrice ?>" step="500" value="<?= $maxPrice ?>">
            </div>

            <div class="col-md-3">
                <label class="form-label fw-bold">Сортировка</label>
                <select id="sort-items" class="form-select">
                    <option value="price_asc">Сначала дешевле</option>
                    <option value="price_desc">Сначала дороже</option>
                    <option value="name_asc">По названию (А-Я)</option>
                    <option value="name_desc">По названию (Я-А)</option>
                </select>
            </div>
        </div>
    </div>

    <div class="row g-4" id="catalog-grid">
        <?php foreach ($events as $event): ?>
            <div class="col-lg-4 col-md-6 event-item" 
                 data-price="<?= $event['price'] ?>" 
                 data-age="<?= htmlspecialchars($event['age_limit']) ?>"
                 data-duration="<?= $event['duration_minutes'] ?>"
                 data-name="<?= htmlspecialchars($event['title']) ?>">
                
                <div class="event-card">
<?php $img = !empty($event['photo_path']) ? 'img/events/'.$event['photo_path'] : 'https://images.unsplash.com/photo-1472653431158-6364773b2a56?auto=format&fit=crop&w=600&q=80'; ?>                    <img src="<?= $img ?>" class="event-img" alt="<?= htmlspecialchars($event['title']) ?>">
                    
                    <div class="event-body">
                        <div class="event-tags">
                            <span class="badge-custom">👶 <?= htmlspecialchars($event['age_limit']) ?></span>
                            <span class="badge-custom bg-secondary">⏱ <?= $event['duration_minutes'] ?> мин.</span>
                        </div>
                        <h4 class="event-title mt-2"><?= htmlspecialchars($event['title']) ?></h4>
                        <p class="text-muted small mt-2"><?= mb_strimwidth(htmlspecialchars($event['description']), 0, 90, '...') ?></p>
                        
                        <div class="event-price"><?= number_format($event['price'], 0, '', ' ') ?> ₽</div>
                        
                        <button class="btn btn-outline-custom w-100 mt-3 btn-details" 
                                data-id="<?= $event['id'] ?>"
                                data-title="<?= htmlspecialchars($event['title']) ?>"
                                data-price="<?= number_format($event['price'], 0, '', ' ') ?>"
                                data-desc="<?= htmlspecialchars($event['description']) ?>"
                                data-age="<?= htmlspecialchars($event['age_limit']) ?>"
                                data-dur="<?= $event['duration_minutes'] ?>"
                                data-img="<?= $img ?>">
                            Подробнее
                        </button>
                    </div>
                </div>
            </div>
        <?php endforeach; ?>
        
        <div class="col-12 text-center" id="no-results" style="display: none; padding: 50px 0;">
            <i class="fas fa-search fa-3x text-muted mb-3"></i>
            <h3 class="text-muted">По вашему запросу ничего не найдено</h3>
            <button class="btn btn-primary mt-3" onclick="resetFilters()">Сбросить фильтры</button>
        </div>
    </div>
</div>

<div class="modal fade" id="eventModal" tabindex="-1" aria-hidden="true">
    <div class="modal-dialog modal-lg modal-dialog-centered">
        <div class="modal-content" style="border-radius: 15px; border: none; overflow: hidden;">
            <div class="modal-header border-0 pb-0">
                <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
            </div>
            <div class="modal-body p-4 pt-0">
                <div class="row g-4">
                    <div class="col-md-6">
                        <img id="m-img" src="" class="img-fluid rounded" style="width:100%; height: 300px; object-fit: cover;" alt="Event">
                    </div>
                    <div class="col-md-6 d-flex flex-column">
                        <div class="mb-2">
                            <span class="badge bg-primary" id="m-age"></span>
                            <span class="badge bg-secondary" id="m-dur"></span>
                        </div>
                        <h2 id="m-title" class="fw-bold text-dark"></h2>
                        <p id="m-desc" class="text-muted mt-3" style="flex-grow: 1;"></p>
                        
                        <h3 id="m-price" class="text-primary fw-bold mb-4"></h3>
                        
                       <form action="cart_action.php" method="POST">
                            <input type="hidden" name="action" value="add">
                            <input type="hidden" name="event_id" id="m-id">
                            <button type="submit" class="btn btn-success btn-lg w-100 rounded-pill shadow-sm">
                                <i class="fas fa-cart-plus me-2"></i>Добавить в корзину
                            </button>
                        </form>
                    </div>
                </div>
            </div>
        </div>
    </div>
</div>

<script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>

<script>
document.addEventListener('DOMContentLoaded', () => {
    // 1. Инициализация элементов
    const fSearch = document.getElementById('search-title'); // НОВОЕ ПОЛЕ
    const fAge = document.getElementById('filter-age');
    const fDur = document.getElementById('filter-duration');
    const fPrice = document.getElementById('filter-price');
    const priceVal = document.getElementById('price-val');
    const sortItems = document.getElementById('sort-items');
    const grid = document.getElementById('catalog-grid');
    const noResults = document.getElementById('no-results');
    
    let cards = Array.from(document.querySelectorAll('.event-item'));

    // 2. Инициализация модального окна
    const modalElement = document.getElementById('eventModal');
    const modal = new bootstrap.Modal(modalElement);
    
    const closeBtn = modalElement.querySelector('.btn-close');
    if (closeBtn) {
        closeBtn.addEventListener('click', () => modal.hide());
    }

    // 3. Логика фильтрации
    function applyFilters() {
        let visibleCount = 0;
        const searchVal = fSearch.value.toLowerCase().trim(); // Читаем текст поиска
        const ageVal = fAge.value;
        const durVal = fDur.value;
        const priceMax = parseFloat(fPrice.value);
        const sortVal = sortItems.value;

        cards.forEach(card => {
            const cPrice = parseFloat(card.getAttribute('data-price'));
            const cAge = card.getAttribute('data-age');
            const cDur = card.getAttribute('data-duration');
            const cName = card.getAttribute('data-name').toLowerCase(); // Имя карточки

            // Проверяем все 4 условия (включая поиск)
            let matchSearch = (searchVal === '' || cName.includes(searchVal));
            let matchAge = (ageVal === 'all' || cAge === ageVal);
            let matchDur = (durVal === 'all' || cDur === durVal);
            let matchPrice = (cPrice <= priceMax);

            // Если всё совпало - показываем
            if (matchSearch && matchAge && matchDur && matchPrice) {
                card.style.display = 'block';
                visibleCount++;
            } else {
                card.style.display = 'none';
            }
        });

        noResults.style.display = visibleCount === 0 ? 'block' : 'none';

        let visibleCards = cards.filter(card => card.style.display !== 'none');
        
        visibleCards.sort((a, b) => {
            const pA = parseFloat(a.getAttribute('data-price'));
            const pB = parseFloat(b.getAttribute('data-price'));
            const nA = a.getAttribute('data-name').toLowerCase();
            const nB = b.getAttribute('data-name').toLowerCase();

            if (sortVal === 'price_asc') return pA - pB;
            if (sortVal === 'price_desc') return pB - pA;
            if (sortVal === 'name_asc') return nA.localeCompare(nB);
            if (sortVal === 'name_desc') return nB.localeCompare(nA);
        });

        visibleCards.forEach(card => grid.appendChild(card));
        grid.appendChild(noResults);
    }

    // 4. Слушатели событий
    fSearch.addEventListener('input', applyFilters); // Слушаем каждый ввод символа
    fAge.addEventListener('change', applyFilters);
    fDur.addEventListener('change', applyFilters);
    sortItems.addEventListener('change', applyFilters);
    fPrice.addEventListener('input', (e) => {
        priceVal.textContent = e.target.value;
        applyFilters();
    });

    // 5. Открытие модалки
    document.querySelectorAll('.btn-details').forEach(btn => {
        btn.addEventListener('click', function() {
            document.getElementById('m-id').value = this.dataset.id;
            document.getElementById('m-title').textContent = this.dataset.title;
            document.getElementById('m-desc').textContent = this.dataset.desc;
            document.getElementById('m-price').textContent = this.dataset.price + ' ₽';
            document.getElementById('m-age').textContent = '👶 ' + this.dataset.age;
            document.getElementById('m-dur').textContent = '⏱ ' + this.dataset.dur + ' мин.';
            document.getElementById('m-img').src = this.dataset.img;
            modal.show();
        });
    });

    applyFilters();

    // 6. Авто-открытие из баннера
    const urlParams = new URLSearchParams(window.location.search);
    const showId = urlParams.get('show_id');
    if (showId) {
        const targetBtn = document.querySelector(`.btn-details[data-id="${showId}"]`);
        if (targetBtn) targetBtn.click();
    }
});

// Вынес глобально, чтобы срабатывала из onclick="resetFilters()"
function resetFilters() {
    document.getElementById('search-title').value = ''; // Сбрасываем поиск
    document.getElementById('filter-age').value = 'all';
    document.getElementById('filter-duration').value = 'all';
    let p = document.getElementById('filter-price');
    p.value = p.max;
    document.getElementById('price-val').textContent = p.max;
    document.getElementById('sort-items').value = 'price_asc';
    document.getElementById('filter-age').dispatchEvent(new Event('change')); // Инициируем обновление
}
</script>

<?php
// ПОДКЛЮЧАЕМ ПОДВАЛ (ТОЛЬКО ОДИН РАЗ)
require_once 'footer.php';
?>