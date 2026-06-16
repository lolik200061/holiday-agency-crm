"""
Базовый класс для всех страниц
"""
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
from selenium.common.exceptions import TimeoutException, NoSuchElementException
from utils.logger import get_logger
from config import settings

class BasePage:
    """Базовый класс с общими методами для всех страниц"""
    
    def __init__(self, driver):
        self.driver = driver
        self.logger = get_logger()
        self.wait = WebDriverWait(driver, settings.EXPLICIT_WAIT)
    
    def find_element(self, locator_type, locator_value):
        """Поиск элемента с ожиданием"""
        try:
            element = self.wait.until(
                EC.presence_of_element_located((locator_type, locator_value))
            )
            self.logger.debug(f"Элемент найден: {locator_type}={locator_value}")
            return element
        except TimeoutException:
            self.logger.error(f"Элемент не найден: {locator_type}={locator_value}")
            raise
    
    def find_elements(self, locator_type, locator_value):
        """Поиск нескольких элементов"""
        try:
            elements = self.wait.until(
                EC.presence_of_all_elements_located((locator_type, locator_value))
            )
            self.logger.debug(f"Элементы найдены: {locator_type}={locator_value}, количество: {len(elements)}")
            return elements
        except TimeoutException:
            self.logger.error(f"Элементы не найдены: {locator_type}={locator_value}")
            return []
    
    def click_element(self, locator_type, locator_value):
        """Клик по элементу с ожиданием кликабельности"""
        try:
            element = self.wait.until(
                EC.element_to_be_clickable((locator_type, locator_value))
            )
            element.click()
            self.logger.info(f"Клик по элементу: {locator_type}={locator_value}")
        except TimeoutException:
            self.logger.error(f"Элемент не кликабелен: {locator_type}={locator_value}")
            raise
    
    def send_keys(self, locator_type, locator_value, text):
        """Ввод текста в элемент"""
        try:
            element = self.find_element(locator_type, locator_value)
            element.clear()
            element.send_keys(text)
            self.logger.info(f"Введен текст в {locator_type}={locator_value}: {text[:10]}...")
        except Exception as e:
            self.logger.error(f"Ошибка при вводе текста: {str(e)}")
            raise
    
    def wait_for_element_visible(self, locator_type, locator_value, timeout=10):
        """Ожидание видимости элемента"""
        try:
            wait = WebDriverWait(self.driver, timeout)
            element = wait.until(
                EC.visibility_of_element_located((locator_type, locator_value))
            )
            return element
        except TimeoutException:
            self.logger.warning(f"Элемент не стал видимым: {locator_type}={locator_value}")
            return None
    
    def is_element_present(self, locator_type, locator_value):
        """Проверка наличия элемента"""
        try:
            element = self.driver.find_element(locator_type, locator_value)
            return element is not None
        except NoSuchElementException:
            return False
    
    def get_page_title(self):
        """Получение заголовка страницы"""
        return self.driver.title
    
    def get_current_url(self):
        """Получение текущего URL"""
        return self.driver.current_url
    
    def refresh_page(self):
        """Обновление страницы"""
        self.driver.refresh()
        self.logger.info("Страница обновлена")
    
    def take_screenshot(self, step_name):
        """Создание скриншота через DriverManager"""
        from utils.driver_manager import DriverManager
        driver_manager = DriverManager()
        driver_manager.driver = self.driver
        return driver_manager.take_screenshot(step_name)