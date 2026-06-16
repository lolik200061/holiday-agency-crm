"""
Конфигурационные параметры для тестирования агентства Веселье
"""
import os

# Настройки тестируемого сайта
BASE_URL = "http://holiday.local"
CART_URL = f"{BASE_URL}/cart.php"  # Страница корзины/оформления

BROWSER = "chrome"
HEADLESS = False  # Теперь браузер будет открываться визуально!

SCREEN_RESOLUTIONS = [
    (1920, 1080),  # Desktop
]

# Таймауты
IMPLICIT_WAIT = 5
EXPLICIT_WAIT = 10

# Пути для сохранения результатов
PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LOGS_DIR = os.path.join(PROJECT_ROOT, "logs")
SCREENSHOTS_DIR = os.path.join(PROJECT_ROOT, "screenshots")
REPORTS_DIR = os.path.join(PROJECT_ROOT, "reports")

# Создание директорий
for directory in [LOGS_DIR, SCREENSHOTS_DIR, REPORTS_DIR]:
    os.makedirs(directory, exist_ok=True)

LOG_FILE = os.path.join(LOGS_DIR, "test_log.txt")
REPORT_FILE = os.path.join(REPORTS_DIR, "test_report.html")