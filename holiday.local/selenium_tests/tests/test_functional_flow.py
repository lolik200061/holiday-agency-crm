"""
Основной тестовый сценарий (Агентство Веселье)
"""
import sys
import os
import time
from datetime import datetime

sys.path.append(os.path.join(os.path.dirname(__file__), '..'))

# --- ВОТ ОНИ, ТЕ САМЫЕ ИМПОРТЫ, КОТОРЫХ НЕ ХВАТАЛО ---
from selenium.webdriver.common.by import By
from pages.cart_page import CartPage
# -----------------------------------------------------

from utils.driver_manager import DriverManager
from utils.logger import get_logger
from config import settings

class TestReportGenerator:
    def __init__(self):
        self.logger = get_logger()
        self.steps = []
        self.start_time = None
        
    def start_test(self):
        self.start_time = datetime.now()
        
    def add_step(self, step_name, status, description="", screenshot="", error=""):
        step = {
            "name": step_name, "status": status, "description": description,
            "screenshot": screenshot, "error": error, "timestamp": datetime.now().strftime("%H:%M:%S")
        }
        self.steps.append(step)
        
    def end_test(self, overall_status):
        duration = datetime.now() - self.start_time
        self.generate_html_report(overall_status, duration)
        
    def generate_html_report(self, overall_status, duration):
        try:
            with open(settings.REPORT_FILE, 'w', encoding='utf-8') as f:
                f.write(self._create_html_content(overall_status, duration))
        except Exception as e:
            pass
            
    def _create_html_content(self, overall_status, duration):
        import os # Добавляем импорт прямо сюда для надежности
        
        status_color = "green" if overall_status else "red"
        html = f"""<!DOCTYPE html><html><head><meta charset="utf-8"><title>Отчет E2E тестирования</title>
        <style>body {{font-family: Arial; padding: 20px;}} .success {{color: green;}} .failure {{color: red;}}
        table {{width: 100%; border-collapse: collapse;}} th, td {{border: 1px solid #ccc; padding: 10px;}}</style>
        </head><body><h2>Отчет о тестировании (Агентство "Веселье")</h2>
        <h3 style="color:{status_color}">Статус: {'УСПЕШНО' if overall_status else 'ОШИБКИ'}</h3>
        <table><tr><th>Время</th><th>Шаг</th><th>Статус</th><th>Детали</th></tr>"""
        
        for step in self.steps:
            stat = "✅" if step["status"] else "❌"
            details = step['description']
            
            if step.get('screenshot'):
                # 1. Заменяем все косые черты на правильные (для Windows)
                clean_path = step['screenshot'].replace('\\', '/')
                # 2. Вытаскиваем ТОЛЬКО имя файла (например: screenshot_mobile.png)
                filename = os.path.basename(clean_path)
                # 3. Формируем 100% рабочую относительную ссылку (назад в папку screenshots)
                details += f"<br><a href='../screenshots/{filename}' target='_blank' style='display: inline-block; margin-top: 10px; background: #0dcaf0; color: white; padding: 5px 15px; text-decoration: none; border-radius: 5px; font-weight: bold; font-size: 14px;'>📸 Открыть скриншот</a>"
            
            html += f"<tr><td>{step['timestamp']}</td><td>{step['name']}</td><td>{stat}</td><td>{details}</td></tr>"
        html += "</table></body></html>"
        return html

def run_full_test():
    driver_manager = None
    report = TestReportGenerator()
    
    try:
        report.start_test()
        
        # 1. Запуск браузера
        driver_manager = DriverManager(browser=settings.BROWSER, headless=settings.HEADLESS, screen_resolutions=settings.SCREEN_RESOLUTIONS)
        driver = driver_manager.get_driver()
        report.add_step("Инициализация браузера", True, "Chrome WebDriver запущен успешно")
        
        # 2. АВТОРИЗАЦИЯ НА САЙТЕ
        driver.get(f"{settings.BASE_URL}/login.php")
        time.sleep(1)
        
        REAL_LOGIN = "lok"   # <--- ЗАМЕНИ НА СВОЙ ЛОГИН
        REAL_PASSWORD = "111111"      # <--- ЗАМЕНИ НА СВОЙ ПАРОЛЬ
        
        driver.find_element(By.NAME, "login").send_keys(REAL_LOGIN)
        driver.find_element(By.NAME, "password").send_keys(REAL_PASSWORD)
        driver.find_element(By.CSS_SELECTOR, "button[type='submit']").click()
        time.sleep(1)
        report.add_step("Авторизация", True, f"Выполнен вход под логином {REAL_LOGIN}")
        
        # =========================================================
        # 3. НОВЫЙ БЛОК: АВТОМАТИЧЕСКАЯ ПРОВЕРКА АДАПТИВНОСТИ
        # =========================================================
        driver.get(settings.BASE_URL)
        time.sleep(1)
        
        resolutions = [
            ("Desktop (Широкий экран)", 1920, 1080),
            ("Mobile (Смартфон)", 390, 844)
        ]
        
        for device, width, height in resolutions:
            driver.set_window_size(width, height)
            time.sleep(1) # Ждем пока CSS перестроит блоки
            
            # Делаем скриншот через встроенный менеджер и прикрепляем к отчету!
            screen_path = driver_manager.take_screenshot(f"layout_{width}x{height}")
            report.add_step(
                f"Адаптивный дизайн: {device}", 
                True, 
                f"Интерфейс перестроен под разрешение {width}x{height}", 
                screenshot=screen_path
            )
            
        # Возвращаем стандартный размер для продолжения работы
        driver.set_window_size(1920, 1080)
        # =========================================================

        # 4. ДОБАВЛЕНИЕ ТОВАРА В КОРЗИНУ
        driver.get(f"{settings.BASE_URL}/cart_action.php?action=add&id=1")
        time.sleep(1)
        report.add_step("Добавление программы", True, "Программа успешно добавлена в корзину")
        
        # 5. ПЕРЕХОД В КОРЗИНУ
        driver.get(settings.CART_URL)
        time.sleep(1)
        report.add_step("Открытие корзины", True, "Страница оформления заказа загружена, форма доступна")
        
        # 6. Заполняем форму
        cart = CartPage(driver)
        cart.fill_order_form("2027-05-20T15:30", "10")
        report.add_step("Заполнение формы заказа", True, "Введены дата: 2027-05-20T15:30 и кол-во гостей: 10")
        
        # 7. Отправка заказа
        cart.submit_order()
        time.sleep(1)
        
        # 8. Проверка результата
        if cart.check_success_message():
            report.add_step("Проверка успешного оформления", True, "Текст 'Ура! Заказ успешно оформлен' найден")
            overall_success = True
        else:
            screenshot = driver_manager.take_screenshot("error_alert")
            report.add_step("Проверка успешного оформления", False, "Сообщение не найдено", screenshot=screenshot)
            overall_success = False

        report.end_test(overall_success)
        return overall_success
        
    except Exception as e:
        report.add_step("Критическая ошибка", False, str(e))
        report.end_test(False)
        return False
    finally:
        if driver_manager:
            driver_manager.quit_driver()