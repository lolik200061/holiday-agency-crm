"""
Страница оформления заказа (Корзина)
"""
from .base_page import BasePage
from .page_locators import CartPageLocators
from utils.logger import get_logger

class CartPage(BasePage):
    
    def __init__(self, driver):
        super().__init__(driver)
        self.locators = CartPageLocators
        self.logger = get_logger()
    
    def fill_order_form(self, date_val, guests_val):
        """Заполнение формы заказа"""
        self.logger.info("Начинаем заполнение формы заказа...")
        
        date_input = self.find_element(*self.locators.EVENT_DATE_INPUT)
        guests_input = self.find_element(*self.locators.GUESTS_INPUT)
        
        # БРОНЕБОЙНЫЙ JS ДЛЯ ОБОИХ ПОЛЕЙ
        self.driver.execute_script("""
            // Вставляем дату и отключаем проверку браузера
            arguments[0].value = arguments[2];
            arguments[0].removeAttribute('required');
            arguments[0].dispatchEvent(new Event('input', { bubbles: true }));
            
            // Вставляем гостей и отключаем проверку браузера
            arguments[1].value = arguments[3];
            arguments[1].removeAttribute('required');
            arguments[1].dispatchEvent(new Event('input', { bubbles: true }));
        """, date_input, guests_input, date_val, str(guests_val))
        
    def submit_order(self):
        """Нажатие кнопки оформления"""
        btn = self.find_element(*self.locators.SUBMIT_BTN)
        # Магический клик через JavaScript (игнорирует перекрытие другими элементами)
        self.driver.execute_script("arguments[0].click();", btn)
        self.logger.info("Кнопка 'Оформить заказ' нажата (через JS)")
        
    def check_success_message(self):
        """Проверка появления зеленой таблички об успехе"""
        element = self.wait_for_element_visible(*self.locators.SUCCESS_ALERT, timeout=5)
        if element and "Ура! Заказ успешно оформлен" in element.text:
            return True
        return False