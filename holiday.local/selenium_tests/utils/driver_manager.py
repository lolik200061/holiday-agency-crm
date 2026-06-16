"""
Управление WebDriver для тестирования
"""
import os
import time
from selenium import webdriver
from selenium.webdriver.chrome.service import Service
from selenium.webdriver.chrome.options import Options
from selenium.common.exceptions import WebDriverException
from config import settings
from utils.logger import get_logger

class DriverManager:
    def __init__(self, browser="chrome", headless=True, screen_resolutions=None):
        self.logger = get_logger()
        self.browser = browser
        self.headless = headless
        self.screen_resolutions = screen_resolutions or [(1920, 1080)]
        self.current_resolution_index = 0
        self.driver = None
        
    def get_driver(self):
        try:
            if self.browser.lower() == "chrome":
                self.driver = self._create_chrome_driver()
            else:
                raise ValueError(f"Браузер {self.browser} не поддерживается")
            
            self.driver.implicitly_wait(settings.IMPLICIT_WAIT)
            if self.screen_resolutions:
                self._set_screen_resolution(0)
            
            self.logger.info(f"WebDriver создан: {self.browser}, headless={self.headless}")
            return self.driver
        except WebDriverException as e:
            self.logger.error(f"Ошибка при создании WebDriver: {str(e)}")
            raise
    
    def _create_chrome_driver(self):
        chrome_options = Options()
        if self.headless:
            chrome_options.add_argument("--headless=new")
        
        chrome_options.add_argument("--no-sandbox")
        chrome_options.add_argument("--disable-dev-shm-usage")
        chrome_options.add_argument("--window-size=1920,1080")
        
        service = Service()
        driver = webdriver.Chrome(service=service, options=chrome_options)
        return driver
    
    def _set_screen_resolution(self, index):
        if index < len(self.screen_resolutions):
            width, height = self.screen_resolutions[index]
            self.driver.set_window_size(width, height)
            self.current_resolution_index = index
    
    def take_screenshot(self, step_name):
        try:
            timestamp = time.strftime("%Y%m%d_%H%M%S")
            filename = f"screenshot_{step_name}_{timestamp}.png"
            filepath = os.path.join(settings.SCREENSHOTS_DIR, filename)
            self.driver.save_screenshot(filepath)
            
            relative_path = os.path.join("screenshots", filename)
            return relative_path
        except Exception as e:
            self.logger.error(f"Ошибка при создании скриншота: {str(e)}")
            return None
    
    def quit_driver(self):
        if self.driver:
            try:
                self.driver.quit()
                self.logger.info("WebDriver закрыт")
            except Exception as e:
                self.logger.error(f"Ошибка при закрытии WebDriver: {str(e)}")