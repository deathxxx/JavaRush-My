# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.common.exceptions import NoSuchElementException, WebDriverException
# import logging
# import time

# # Настройка логирования
# logging.basicConfig(filename='selenium_search.log', level=logging.DEBUG,
#                     format='%(asctime)s %(levelname)s:%(message)s')

# def find_element_with_retries(driver, selector, retries=3, wait_time=2):






# def main():
#     # Здесь необходимо указать путь к драйверу и URL страницы для тестирования
#     url = 'https://example.com'

#     # Создаем экземпляр драйвера браузера
#     driver = webdriver.Chrome()
    
#     try:
#         driver.get(url)
#         # Пример селектора
#         css_selector = '#some-element'
#         find_element_with_retries(driver, css_selector)
#     finally:
#         driver.quit()

# main()


#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.common.exceptions import NoSuchElementException, WebDriverException
import logging
import time

# Настройка логирования
logging.basicConfig(filename='selenium_search.log', level=logging.DEBUG,
                    format='%(asctime)s %(levelname)s:%(message)s')

def find_element_with_retries(driver, selector, retries=3, wait_time=2):
    for attempt in range(1, retries + 1):
        logging.info(f'Попытка {attempt} из {retries}: Поиск элемента с селектором "{selector}"')
        try:
            element = driver.find_element(By.CSS_SELECTOR, selector)
            logging.info(f'Попытка {attempt}: элемент найден.')
            return element
        except NoSuchElementException as e:
            logging.warning(f'Попытка {attempt} не удалась: элемент не найден. Ошибка: {e.msg}')
        except WebDriverException as e:
            # Любая другая ошибка Selenium: неверный селектор, закрытое окно браузера и т.п.
            logging.error(f'Попытка {attempt} не удалась: ошибка Selenium {type(e).__name__}: {e.msg}')
        except Exception as e:
            logging.exception(f'Попытка {attempt} не удалась: непредвиденная ошибка {type(e).__name__}: {e}')
        if attempt < retries:
            time.sleep(wait_time)

    logging.error(f'Элемент с селектором "{selector}" не найден после {retries} попыток.')
    return None

def main():
    # Здесь необходимо указать путь к драйверу и URL страницы для тестирования
    url = 'https://example.com'

    # Создаем экземпляр драйвера браузера
    driver = webdriver.Chrome()

    try:
        driver.get(url)
        # Пример селектора
        css_selector = '#some-element'
        find_element_with_retries(driver, css_selector)
    finally:
        driver.quit()

main()
