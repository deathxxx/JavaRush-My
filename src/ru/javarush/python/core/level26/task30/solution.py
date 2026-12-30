# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.chrome.service import Service as ChromeService
# from webdriver_manager.chrome import ChromeDriverManager
# from selenium.common.exceptions import NoSuchElementException, WebDriverException
# import logging

# # Настройка логирования
# logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# # URL и количество страниц
# URL = "https://example.com/page"
# total_pages = 5  # Постоянная величина: общее количество страниц для сбора данных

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

# def collect_data_from_page(driver):
#     """Собирает данные из элементов с идентификатором 'data_item' на текущей странице."""
#     # find_elements не выбрасывает исключение, а возвращает пустой список
#     elements = driver.find_elements(By.ID, "data_item")
#     if not elements:
#         logging.warning("Элементы с идентификатором 'data_item' не найдены на текущей странице.")
#     data_items = [element.text for element in elements]
#     logging.info("Собрано %d элементов данных на текущей странице.", len(data_items))
#     return data_items

# def go_to_next_page(driver, page_number):
#     """Переходит на указанную страницу по нумерованной ссылке. Возвращает True, если переход выполнен."""
#     try:
#         next_page_link = driver.find_element(By.LINK_TEXT, str(page_number))
#     except NoSuchElementException:
#         logging.warning("Ссылка на страницу %d не найдена.", page_number)
#         return False
#     next_page_link.click()
#     logging.info("Перешел на страницу %d.", page_number)
#     return True

# def main():



  

# main()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.chrome.service import Service as ChromeService
from webdriver_manager.chrome import ChromeDriverManager
from selenium.common.exceptions import NoSuchElementException, WebDriverException
import logging

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# URL и количество страниц
URL = "https://example.com/page"
total_pages = 5  # Постоянная величина: общее количество страниц для сбора данных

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

def collect_data_from_page(driver):
    """Собирает данные из элементов с идентификатором 'data_item' на текущей странице."""
    # find_elements не выбрасывает исключение, а возвращает пустой список
    elements = driver.find_elements(By.ID, "data_item")
    if not elements:
        logging.warning("Элементы с идентификатором 'data_item' не найдены на текущей странице.")
    data_items = [element.text for element in elements]
    logging.info("Собрано %d элементов данных на текущей странице.", len(data_items))
    return data_items

def go_to_next_page(driver, page_number):
    """Переходит на указанную страницу по нумерованной ссылке. Возвращает True, если переход выполнен."""
    try:
        next_page_link = driver.find_element(By.LINK_TEXT, str(page_number))
    except NoSuchElementException:
        logging.warning("Ссылка на страницу %d не найдена.", page_number)
        return False
    next_page_link.click()
    logging.info("Перешел на страницу %d.", page_number)
    return True

def main():
    driver = setup_driver()
    all_data = []

    if driver:
        try:
            driver.get(URL)  # Открываем начальную страницу
            logging.info("Открыта начальная страница: %s", URL)

            for page in range(1, total_pages + 1):
                data = collect_data_from_page(driver)
                all_data.extend(data)
                # Переходим на следующую страницу, если это не последняя;
                # если ссылки на нее нет, страниц меньше, чем total_pages, и сбор окончен
                if page < total_pages and not go_to_next_page(driver, page + 1):
                    break
        finally:
            driver.quit()
            logging.info("Веб-драйвер закрыт.")
    else:
        logging.error("Не удалось инициализировать веб-драйвер.")

    # Выводим собранные данные в консоль
    print("Собранные данные:", all_data)

main()
