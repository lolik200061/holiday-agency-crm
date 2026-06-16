"""
Локаторы элементов для сайта holiday.local
"""
from selenium.webdriver.common.by import By

class CartPageLocators:
    """Локаторы для страницы оформления заказа"""
    # Ищем по атрибуту name
    EVENT_DATE_INPUT = (By.NAME, "event_datetime")
    GUESTS_INPUT = (By.NAME, "participants_count")
    SUBMIT_BTN = (By.NAME, "checkout")
    SUCCESS_ALERT = (By.CSS_SELECTOR, ".alert-success")