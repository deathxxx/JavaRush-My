# import logging
# from selenium import webdriver
# from selenium.common.exceptions import TimeoutException
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait

# # Настройка логирования


# # Страница и id элемента для сценария: учебная форма с сайта Selenium и ее текстовое поле
# URL = 'https://www.selenium.dev/selenium/web/web-form.html'
# ELEMENT_ID = 'my-text-id'
# SCREENSHOT_FILE = 'error_screenshot.png'

# # Драйвер создается внутри try; до этого момента его нет


# def save_error_screenshot():
#     """Сохраняет скриншот текущей страницы, если браузер успел запуститься."""


# try:
#     # Шаг 1: запуск браузера


#     # Шаг 2: открытие страницы


#     # Шаг 3: поиск элемента по id (с ожиданием, пока он появится на странице)


#     # Шаг 4: взаимодействие с элементом (ввод текста в поле)


# except TimeoutException:


# except Exception as e:


# finally:
#     # Закрытие браузера, если он был запущен



#_____________________________
import logging
from selenium import webdriver
from selenium.common.exceptions import TimeoutException
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# Страница и id элемента для сценария: учебная форма с сайта Selenium и ее текстовое поле
URL = 'https://www.selenium.dev/selenium/web/web-form.html'
ELEMENT_ID = 'my-text-id'
SCREENSHOT_FILE = 'error_screenshot.png'

# Драйвер создается внутри try; до этого момента его нет
driver = None


def save_error_screenshot():
    """Сохраняет скриншот текущей страницы, если браузер успел запуститься."""
    if driver is None:
        logging.error('Браузер не запущен, скриншот сохранить нельзя')
        return
    if driver.save_screenshot(SCREENSHOT_FILE):
        logging.info('Скриншот страницы сохранен как %s', SCREENSHOT_FILE)
    else:
        logging.error('Не удалось сохранить скриншот %s', SCREENSHOT_FILE)


try:
    # Шаг 1: запуск браузера
    logging.info('Шаг 1. Запуск браузера: начало')
    driver = webdriver.Chrome()
    logging.info('Шаг 1. Запуск браузера: завершен')

    # Шаг 2: открытие страницы
    logging.info('Шаг 2. Открытие страницы %s: начало', URL)
    driver.get(URL)
    logging.info('Шаг 2. Открытие страницы: завершено, заголовок "%s"', driver.title)

    # Шаг 3: поиск элемента по id (с ожиданием, пока он появится на странице)
    logging.info('Шаг 3. Поиск элемента с id "%s": начало', ELEMENT_ID)
    element = WebDriverWait(driver, 10).until(
        EC.presence_of_element_located((By.ID, ELEMENT_ID))
    )
    logging.info('Шаг 3. Поиск элемента: завершен, найден тег <%s>', element.tag_name)

    # Шаг 4: взаимодействие с элементом (ввод текста в поле)
    logging.info('Шаг 4. Взаимодействие с элементом: начало')
    element.clear()
    element.send_keys('Привет, Selenium!')
    logging.info('Шаг 4. Взаимодействие с элементом: завершено, значение поля "%s"',
                 element.get_attribute('value'))

except TimeoutException:
    logging.error('Элемент с id "%s" не найден на странице за 10 секунд', ELEMENT_ID)
    save_error_screenshot()

except Exception as e:
    logging.error('Произошла ошибка: %s', e)
    save_error_screenshot()

finally:
    # Закрытие браузера, если он был запущен
    if driver is not None:
        logging.info('Закрытие браузера: начало')
        driver.quit()
        logging.info('Закрытие браузера: завершено')
