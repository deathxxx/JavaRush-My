# import csv
# import logging
# import time
# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Настройка логирования
# def setup_logging():
#     logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# # Инициализация драйвера браузера
# def setup_driver():
#     driver = webdriver.Chrome()
#     return driver

# # Загрузка страницы
# def load_page(driver, url):
#     logging.info(f"Загрузка страницы: {url}")
#     driver.get(url)
#     time.sleep(2)  # Ожидание полной загрузки страницы
#     logging.info("Страница успешно загружена.")

# # Извлечение данных со страницы
# def extract_data(driver):
#     logging.info("Извлечение данных со страницы.")
#     data = []
#     elements = driver.find_elements(By.CSS_SELECTOR, "div.someClass")  # Измените селектор при необходимости
#     for element in elements:
#         data.append(element.text)
#     logging.info("Извлечение данных завершено.")
#     return data

# # Сохранение данных в CSV файл
# def save_data(data, filename):
#     logging.info(f"Сохранение данных в файл {filename}")
#     with open(filename, 'w', newline='', encoding='utf-8') as csvfile:
#         writer = csv.writer(csvfile)
#         writer.writerow(['Данные'])  # Заголовок столбца
#         for row in data:
#             writer.writerow([row])
#     logging.info("Данные успешно сохранены.")

# # Основная функция
# def main():
#     # Список URL для обработки
#     urls = [
#         "https://example.com/page1",
#         "https://example.com/page2",
#         # Добавьте другие URL при необходимости
#     ]

#     output_file = "extracted_data.csv"  # Имя файла для сохранения данных
#      # Настройка логирования
#      # Инициализация драйвера браузера
#      # Список для хранения всех извлеченных данных


#             # Загрузка страницы
#             # Извлечение данных
#             # Добавление извлеченных данных в общий список

#      # Сохранение данных в файл
#      # Закрытие драйвера браузера


# # Запуск основной функции
# main()



#_____________________________
import csv
import logging
import time
from selenium import webdriver
from selenium.webdriver.common.by import By

# Настройка логирования
def setup_logging():
    logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# Инициализация драйвера браузера
def setup_driver():
    driver = webdriver.Chrome()
    return driver

# Загрузка страницы
def load_page(driver, url):
    logging.info(f"Загрузка страницы: {url}")
    driver.get(url)
    time.sleep(2)  # Ожидание полной загрузки страницы
    logging.info("Страница успешно загружена.")

# Извлечение данных со страницы
def extract_data(driver):
    logging.info("Извлечение данных со страницы.")
    data = []
    elements = driver.find_elements(By.CSS_SELECTOR, "div.someClass")  # Измените селектор при необходимости
    for element in elements:
        data.append(element.text)
    logging.info("Извлечение данных завершено.")
    return data

# Сохранение данных в CSV файл
def save_data(data, filename):
    logging.info(f"Сохранение данных в файл {filename}")
    with open(filename, 'w', newline='', encoding='utf-8') as csvfile:
        writer = csv.writer(csvfile)
        writer.writerow(['Данные'])  # Заголовок столбца
        for row in data:
            writer.writerow([row])
    logging.info("Данные успешно сохранены.")

# Основная функция
def main():
    # Список URL для обработки
    urls = [
        "https://example.com/page1",
        "https://example.com/page2",
        # Добавьте другие URL при необходимости
    ]

    output_file = "extracted_data.csv"  # Имя файла для сохранения данных
    setup_logging()  # Настройка логирования
    driver = setup_driver()  # Инициализация драйвера браузера
    all_data = []  # Список для хранения всех извлеченных данных

    for url in urls:
        load_page(driver, url)  # Загрузка страницы
        data = extract_data(driver)  # Извлечение данных
        all_data.extend(data)  # Добавление извлеченных данных в общий список

    save_data(all_data, output_file)  # Сохранение данных в файл
    driver.quit()  # Закрытие драйвера браузера
    logging.info("Выполнение скрипта завершено.")

# Запуск основной функции
main()
