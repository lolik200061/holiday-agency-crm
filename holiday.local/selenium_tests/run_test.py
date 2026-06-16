"""
Основной файл для запуска тестов (Агентство Веселье)
"""
import os
import sys

# Добавляем путь к текущей папке, чтобы Python видел наши модули config, pages, utils и tests
sys.path.append(os.path.dirname(os.path.abspath(__file__)))

# Импортируем главную функцию запуска из нашего тестового сценария
from tests.test_functional_flow import run_full_test
from config import settings

if __name__ == "__main__":
    print("=" * 60)
    print("Автоматизированное тестирование (Агентство 'Веселье')")
    print(f"Сайт: {settings.BASE_URL}")
    print(f"Браузер: {settings.BROWSER} (headless: {settings.HEADLESS})")
    print("=" * 60)
    
    print("\nЗапуск тестирования...")
    print(f"Подробный лог будет записан в файл: {os.path.abspath(settings.LOG_FILE)}")
    print(f"HTML отчет будет создан в: {os.path.abspath(settings.REPORT_FILE)}")
    print("=" * 60)
    
    # Запускаем сам тест
    success = run_full_test()
    
    print("=" * 60)
    if success:
        print("\n✅ Тестирование успешно завершено! Ошибок не выявлено.")
    else:
        print("\n❌ Тестирование завершено с ошибками. Проверьте скриншоты и логи.")
    
    print("\nПроверьте файлы отчетов:")
    print(f"  Отчет: {os.path.abspath(settings.REPORT_FILE)}")
    
    # Завершаем программу с правильным системным кодом (0 - успех, 1 - ошибка)
    sys.exit(0 if success else 1)