"""
Робот-фотограф для проверки адаптивного дизайна
"""
import time
import os
from selenium import webdriver

# Настройка папки для сохранения
if not os.path.exists("screenshots"):
    os.makedirs("screenshots")

print("Запускаем браузер...")
options = webdriver.ChromeOptions()
driver = webdriver.Chrome(options=options)

# Разрешения экранов для диплома
resolutions = [
    ("1_Desktop", 1920, 1080),
    ("2_Laptop", 1366, 768),
    ("3_Tablet", 768, 1024),
    ("4_Mobile", 390, 844)
]

try:
    print("Открываем сайт holiday.local...")
    driver.get("http://holiday.local")
    time.sleep(2) # Ждем загрузки картинок

    # Проходимся по всем размерам по очереди
    for device_name, width, height in resolutions:
        print(f"Делаем фото устройства: {device_name} ({width}x{height})")
        
        # Магия Селениума: меняем размер окна
        driver.set_window_size(width, height)
        time.sleep(1) # Даем сайту 1 секунду на перестроение блоков
        
        # Делаем скриншот
        file_path = f"screenshots/{device_name}.png"
        driver.save_screenshot(file_path)

    print("\n✅ Ура! Все скриншоты готовы. Ищи их в папке 'screenshots'.")

finally:
    driver.quit()