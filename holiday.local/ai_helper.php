<?php
// ai_helper.php
session_start();
require_once 'db.php';
header('Content-Type: application/json');

if (!isset($_SESSION['bot_memory'])) {
    $_SESSION['bot_memory'] = ['age_category' => null, 'budget' => null, 'theme' => null];
}

$raw_query = $_POST['query'] ?? '';
$query = mb_strtolower(trim($raw_query), 'UTF-8');
$response = ['answer' => '', 'options' => []];

// 1. Получаем реальные категории из БД
$stmt = $pdo->query("SELECT DISTINCT age_limit FROM events WHERE age_limit IS NOT NULL AND age_limit != ''");
$db_ages = $stmt->fetchAll(PDO::FETCH_COLUMN);
natsort($db_ages);
$db_ages = array_values($db_ages);

// 2. Сброс памяти
if (str_contains($query, 'сброс') || str_contains($query, 'сначала') || str_contains($query, 'заново') || $query === 'привет') {
    $_SESSION['bot_memory'] = ['age_category' => null, 'budget' => null, 'theme' => null];
    $response['answer'] = 'Давайте начнем! 🎈 Для какого возраста ищем программу?';
    foreach ($db_ages as $age) {
        $response['options'][] = ['label' => $age];
    }
    echo json_encode($response);
    exit;
}

// --- 3. РАСПОЗНАВАНИЕ ТЕКСТА И КНОПОК ---

$age_updated = false;

// А.1) Ищем явное указание возраста: "5 лет", "сыну 5", "исполняется 10" или просто одиночную цифру
if (preg_match('/(\d{1,2})\s*(лет|год|года|годика)/u', $query, $matches) || 
    preg_match('/(?:ребенку|сыну|дочери|исполняется|детям|возраст|на)\s*(\d{1,2})/u', $query, $matches) ||
    preg_match('/^(\d{1,2})$/', $query, $matches)) {
    
    $age = intval($matches[1]);
    
    // Распределяем цифру по твоим строгим категориям
    if ($age >= 18) { $_SESSION['bot_memory']['age_category'] = '18+'; }
    elseif ($age >= 16) { $_SESSION['bot_memory']['age_category'] = '16+'; }
    elseif ($age >= 12) { $_SESSION['bot_memory']['age_category'] = '12+'; }
    elseif ($age >= 10) { $_SESSION['bot_memory']['age_category'] = '10+'; }
    elseif ($age >= 6) { $_SESSION['bot_memory']['age_category'] = '6+'; }
    else { $_SESSION['bot_memory']['age_category'] = '0+'; } 
    
    $age_updated = true;
}

// А.2) Точные категории из базы (0+, 6+, 10+...), на случай нажатия кнопки
if (!$age_updated) {
    $db_ages_search = $db_ages;
    usort($db_ages_search, fn($a, $b) => mb_strlen($b) - mb_strlen($a)); 
    foreach ($db_ages_search as $db_age) {
        if (str_contains($query, mb_strtolower($db_age, 'UTF-8'))) {
            $_SESSION['bot_memory']['age_category'] = $db_age;
            break;
        }
    }
}

// Б) РАСПОЗНАВАНИЕ БЮДЖЕТА (ИСПРАВЛЕНО!)
// Убираем пробелы, чтобы "7 000" читалось как "7000"
$clean_query_for_budget = str_replace(' ', '', $query); 

if (str_contains($clean_query_for_budget, '10000')) {
    $_SESSION['bot_memory']['budget'] = 10000;
} elseif (str_contains($clean_query_for_budget, '25000')) {
    $_SESSION['bot_memory']['budget'] = 25000;
} elseif (str_contains($query, 'не ограничен')) {
    $_SESSION['bot_memory']['budget'] = 999999;
} elseif (preg_match('/(\d{3,6})/', $clean_query_for_budget, $matches)) {
    // Ловим ЛЮБЫЕ числа от 3 до 6 цифр подряд (например: 7000, 15000, 500)
    $val = intval($matches[1]);
    if ($val >= 500) { // Если число больше или равно 500, считаем это бюджетом (в рублях)
        $_SESSION['bot_memory']['budget'] = $val;
    }
}

// В) Распознавание тематики
$themes_map = [
    'квест' => ['квест', 'игра', 'бродилка', 'мафия', 'поиск', 'детектив'],
    'шоу' => ['шоу', 'тесла', 'крио', 'наука', 'опыт', 'химия', 'дискотека', 'пенн'],
    'мастер-класс' => ['мастер', 'мк', 'кулинар', 'готовить', 'своими руками'],
    'хоррор' => ['хоррор', 'страшн', 'ужас', 'монстр', 'зомби', 'ночной']
];
foreach ($themes_map as $key => $synonyms) {
    foreach ($synonyms as $syn) {
        if (str_contains($query, $syn)) {
            $_SESSION['bot_memory']['theme'] = $key;
            break 2;
        }
    }
}

// --- 4. ЖЕСТКАЯ ФИЛЬТРАЦИЯ ---
$stmt = $pdo->query("SELECT id, title, description, price, age_limit FROM events");
$all_events = $stmt->fetchAll(PDO::FETCH_ASSOC);
$scored_results = [];

foreach ($all_events as $event) {
    $score = 0;
    
    // ФИЛЬТР ВОЗРАСТА
    if ($_SESSION['bot_memory']['age_category'] !== null) {
        if (trim($event['age_limit']) !== trim($_SESSION['bot_memory']['age_category'])) continue; 
    }

    // ФИЛЬТР БЮДЖЕТА
    if ($_SESSION['bot_memory']['budget'] !== null) {
        if ($event['price'] > $_SESSION['bot_memory']['budget']) continue; 
    }

    // БАЛЛЫ ТЕМАТИКИ
    if ($_SESSION['bot_memory']['theme'] !== null) {
        $theme = $_SESSION['bot_memory']['theme'];
        if (str_contains(mb_strtolower($event['title']), $theme)) $score += 100;
        if (str_contains(mb_strtolower($event['description']), $theme)) $score += 40;
    }

    $score += 1; 
    $event['score'] = $score;
    $scored_results[] = $event;
}

usort($scored_results, fn($a, $b) => $b['score'] <=> $a['score']);
$top_results = array_slice($scored_results, 0, 3);

// --- 5. ГЕНЕРАЦИЯ ОТВЕТА ---
if (empty($_SESSION['bot_memory']['age_category'])) {
    $response['answer'] = "С удовольствием помогу! Укажите возрастную категорию: 🎈";
    foreach ($db_ages as $age) {
        $response['options'][] = ['label' => $age];
    }
} 
elseif (!empty($top_results)) {
    $count = count($scored_results);
    $response['answer'] = "Супер! Найдено программ: <b>$count</b> (Возраст: <b>{$_SESSION['bot_memory']['age_category']}</b>). Лучшие варианты:<br><br>";
    
    foreach ($top_results as $item) {
        $response['answer'] .= "🌟 <b>{$item['title']}</b><br>";
        $response['answer'] .= "💰 Цена: " . number_format($item['price'], 0, '', ' ') . " ₽ | 👶 Категория: {$item['age_limit']}<br>";
        $response['answer'] .= "<a href='catalog.php?show_id={$item['id']}' style='color: var(--primary); font-weight: bold;'>Подробнее →</a><br><br>";
    }
    
    $response['answer'] .= "Что делаем дальше?";
    $response['options'] = [
        ['label' => 'До 10 000 ₽'], 
        ['label' => 'До 25 000 ₽'],
        ['label' => 'Сбросить поиск']
    ];
} 
else {
    $response['answer'] = "К сожалению, программ (Возраст: <b>{$_SESSION['bot_memory']['age_category']}</b>";
    if ($_SESSION['bot_memory']['budget']) $response['answer'] .= ", Бюджет до: <b>" . $_SESSION['bot_memory']['budget'] . " ₽</b>";
    $response['answer'] .= ") сейчас нет в наличии. Попробуем изменить фильтры?";
    
    $response['options'] = [['label' => 'Сбросить поиск']];
}

echo json_encode($response);