# import logging
# import csv
# import time
# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.chrome.service import Service as ChromeService
# from webdriver_manager.chrome import ChromeDriverManager
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.common.exceptions import NoSuchElementException, TimeoutException, WebDriverException

# # Настройка логирования
# logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# # Константы
# START_URL = "https://example.com/page/1"  # Первая страница (замените на нужный адрес)
# CSV_FILE = "collected_data.csv"
# DELAY = 2  # Задержка между запросами в секундах

# def setup_driver():
#     """Инициализирует и возвращает ChromeDriver."""
#     try:
#         service = ChromeService(ChromeDriverManager().install())
#         driver = webdriver.Chrome(service=service)
#         logging.info("Веб-драйвер Chrome успешно инициализирован.")
#         return driver
#     except WebDriverException as e:
#         logging.error("Ошибка при инициализации ChromeDriver: %s", e)
#         return None

# def collect_data_from_page(driver, page_number):
#     """Собирает данные из элементов с классом 'content_item' на текущей странице."""
#     # find_elements не выбрасывает исключение, а возвращает пустой список
#     elements = driver.find_elements(By.CLASS_NAME, "content_item")
#     if not elements:
#         logging.warning("Элементы с классом 'content_item' не найдены на странице %d.", page_number)
#         return []
#     data_items = [element.text for element in elements]
#     logging.info("Собрано %d элементов данных на странице %d.", len(data_items), page_number)
#     return data_items

# def save_data_to_csv(data, filename):
#     """Сохраняет данные в CSV файл."""
#     with open(filename, mode="w", newline="", encoding="utf-8") as file:
#         writer = csv.writer(file)
#         writer.writerow(["Page Number", "Data"])
#         for page, items in data.items():
#             writer.writerow([page, "; ".join(items)])  # Объединяем данные одной страницы в одну строку

# def navigate_pages(driver):
#     """Обходит страницы, используя кнопку 'Далее', и собирает данные."""
#     all_data = {}
#     page_number = 1

#     # Открытие первой страницы; дальше переходы выполняются только кнопкой "Далее"
#     driver.get(START_URL)
#     logging.info("Открыта страница: %s", START_URL)

#     while True:
#         # Сбор данных на текущей странице
#         data = collect_data_from_page(driver, page_number)
#         all_data[page_number] = data

#         # Проверка на наличие кнопки "Далее" для перехода на следующую страницу
#         try:
#             next_button = driver.find_element(By.LINK_TEXT, "Далее")
#         except NoSuchElementException:
#             logging.warning("Кнопка 'Далее' отсутствует на странице %d. Завершение навигации.", page_number)
#             break

#         # Выполнение задержки перед переходом для имитации естественного поведения
#         logging.info("Выполнение задержки %d секунд.", DELAY)
#         time.sleep(DELAY)

#         next_button.click()
#         logging.info("Кнопка 'Далее' найдена и нажата. Переход на следующую страницу.")

#         # Ожидание загрузки следующей страницы: старая кнопка исчезает вместе со старой страницей
#         try:
#             WebDriverWait(driver, 10).until(EC.staleness_of(next_button))
#         except TimeoutException:
#             logging.error("Следующая страница не загрузилась. Завершение навигации.")
#             break

#         page_number += 1
#         logging.info("Открыта страница: %s", driver.current_url)

#     return all_data

# def main():





# main()



#_____________________________
import logging
import csv
import time
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.chrome.service import Service as ChromeService
from webdriver_manager.chrome import ChromeDriverManager
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait
from selenium.common.exceptions import NoSuchElementException, TimeoutException, WebDriverException

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# Константы
START_URL = "https://example.com/page/1"  # Первая страница (замените на нужный адрес)
CSV_FILE = "collected_data.csv"
DELAY = 2  # Задержка между запросами в секундах

def setup_driver():
    """Инициализирует и возвращает ChromeDriver."""
    try:
        service = ChromeService(ChromeDriverManager().install())
        driver = webdriver.Chrome(service=service)
        logging.info("Веб-драйвер Chrome успешно инициализирован.")
        return driver
    except WebDriverException as e:
        logging.error("Ошибка при инициализации ChromeDriver: %s", e)
        return None

def collect_data_from_page(driver, page_number):
    """Собирает данные из элементов с классом 'content_item' на текущей странице."""
    # find_elements не выбрасывает исключение, а возвращает пустой список
    elements = driver.find_elements(By.CLASS_NAME, "content_item")
    if not elements:
        logging.warning("Элементы с классом 'content_item' не найдены на странице %d.", page_number)
        return []
    data_items = [element.text for element in elements]
    logging.info("Собрано %d элементов данных на странице %d.", len(data_items), page_number)
    return data_items

def save_data_to_csv(data, filename):
    """Сохраняет данные в CSV файл."""
    with open(filename, mode="w", newline="", encoding="utf-8") as file:
        writer = csv.writer(file)
        writer.writerow(["Page Number", "Data"])
        for page, items in data.items():
            writer.writerow([page, "; ".join(items)])  # Объединяем данные одной страницы в одну строку

def navigate_pages(driver):
    """Обходит страницы, используя кнопку 'Далее', и собирает данные."""
    all_data = {}
    page_number = 1

    # Открытие первой страницы; дальше переходы выполняются только кнопкой "Далее"
    driver.get(START_URL)
    logging.info("Открыта страница: %s", START_URL)

    while True:
        # Сбор данных на текущей странице
        data = collect_data_from_page(driver, page_number)
        all_data[page_number] = data

        # Проверка на наличие кнопки "Далее" для перехода на следующую страницу
        try:
            next_button = driver.find_element(By.LINK_TEXT, "Далее")
        except NoSuchElementException:
            logging.warning("Кнопка 'Далее' отсутствует на странице %d. Завершение навигации.", page_number)
            break

        # Выполнение задержки перед переходом для имитации естественного поведения
        logging.info("Выполнение задержки %d секунд.", DELAY)
        time.sleep(DELAY)

        next_button.click()
        logging.info("Кнопка 'Далее' найдена и нажата. Переход на следующую страницу.")

        # Ожидание загрузки следующей страницы: старая кнопка исчезает вместе со старой страницей
        try:
            WebDriverWait(driver, 10).until(EC.staleness_of(next_button))
        except TimeoutException:
            logging.error("Следующая страница не загрузилась. Завершение навигации.")
            break

        page_number += 1
        logging.info("Открыта страница: %s", driver.current_url)

    return all_data

def main():
    driver = setup_driver()
    if driver:
        try:
            collected_data = navigate_pages(driver)
        finally:
            driver.quit()
            logging.info("Веб-драйвер закрыт.")

        # Сохранение собранных данных в CSV файл
        save_data_to_csv(collected_data, CSV_FILE)
        logging.info("Данные сохранены в файл %s", CSV_FILE)
    else:
        logging.error("Не удалось инициализировать веб-драйвер.")

main()
