# from selenium import webdriver
# from selenium.common.exceptions import NoSuchElementException, WebDriverException
# from selenium.webdriver.common.by import By
# import time

# # Функция для открытия страницы по URL: True, если страница открылась и найдена
# def open_page(driver, url):
#     try:
#         # Открытие страницы
#         driver.get(url)
#         # driver.get() не выбрасывает исключение, когда сервер ответил ошибкой (например, 404),
#         # поэтому код ответа берём из Navigation Timing API браузера
#         status = driver.execute_script(
#             "const nav = performance.getEntriesByType('navigation')[0];"
#             "return nav ? nav.responseStatus : null;"
#         )
#     except WebDriverException as e:
#         # Обработка исключения, если не удаётся открыть страницу
#         print(f"Ошибка при открытии страницы {url}: {e}")
#         return False

#     # Код 404 и другие ошибки сервера: страница не найдена или недоступна
#     if status and status >= 400:
#         print(f"Страница {url} не найдена: сервер ответил кодом {status}")
#         return False
#     return True

# # Функция для извлечения данных с текущей страницы
# def extract_data(driver):
#     try:
#         # Пытаемся найти элемент с классом "content" и извлечь из него текст
#         data_element = driver.find_element(By.CLASS_NAME, "content")
#         return data_element.text
#     except NoSuchElementException:
#         # Если элемент не найден, возвращаем None
#         return None

# def main():
#     # Инициализация драйвера, например, для Chrome или Firefox
#     with webdriver.Chrome() as driver:


#         while True:
#             # Формирование URL с номером страницы


#             # Открытие страницы и проверка на успешность


#             # Извлечение данных с текущей страницы


#             # Проверка на наличие данных на странице


#             # Вывод данных на консоль


#             # Переход к следующей странице

#             # Задержка на 2 секунды между запросами


# # Запуск основной функции
# main()


#_____________________________
from selenium import webdriver
from selenium.common.exceptions import NoSuchElementException, WebDriverException
from selenium.webdriver.common.by import By
import time

# Функция для открытия страницы по URL: True, если страница открылась и найдена
def open_page(driver, url):
    try:
        # Открытие страницы
        driver.get(url)
        # driver.get() не выбрасывает исключение, когда сервер ответил ошибкой (например, 404),
        # поэтому код ответа берём из Navigation Timing API браузера
        status = driver.execute_script(
            "const nav = performance.getEntriesByType('navigation')[0];"
            "return nav ? nav.responseStatus : null;"
        )
    except WebDriverException as e:
        # Обработка исключения, если не удаётся открыть страницу
        print(f"Ошибка при открытии страницы {url}: {e}")
        return False

    # Код 404 и другие ошибки сервера: страница не найдена или недоступна
    if status and status >= 400:
        print(f"Страница {url} не найдена: сервер ответил кодом {status}")
        return False
    return True

# Функция для извлечения данных с текущей страницы
def extract_data(driver):
    try:
        # Пытаемся найти элемент с классом "content" и извлечь из него текст
        data_element = driver.find_element(By.CLASS_NAME, "content")
        return data_element.text
    except NoSuchElementException:
        # Если элемент не найден, возвращаем None
        return None

def main():
    # Инициализация драйвера, например, для Chrome или Firefox
    with webdriver.Chrome() as driver:
        page_number = 1
        base_url = "http://example.com/page/"

        while True:
            # Формирование URL с номером страницы
            url = base_url + str(page_number)
            print(f"Открытие страницы {url}")

            # Открытие страницы и проверка на успешность
            if not open_page(driver, url):
                print(f"Не удалось открыть страницу {page_number}. Завершение.")
                break

            # Извлечение данных с текущей страницы
            data = extract_data(driver)

            # Проверка на наличие данных на странице
            if not data:
                print(f"Данные на странице {page_number} не найдены. Завершение.")
                break

            # Вывод данных на консоль
            print(f"Данные со страницы {page_number}: {data}")

            # Переход к следующей странице
            page_number += 1
            # Задержка на 2 секунды между запросами
            time.sleep(2)

# Запуск основной функции
main()
