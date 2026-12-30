# # Импортируем библиотеки для логирования и работы с веб-браузером
# import logging
# from selenium import webdriver
# from selenium.common.exceptions import WebDriverException

# # Настраиваем модуль логирования
# logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
# logger = logging.getLogger(__name__)

# # Создаем экземпляр веб-драйвера для браузера Chrome
# driver = webdriver.Chrome()

# # Список URL для открытия
# urls_to_open = [
#     "https://www.example.com",
#     "https://www.nonexistentwebsite.com",
#     "https://www.python.org"
# ]

# # Открываем каждую страницу из списка
# for url in urls_to_open:
#     try:
#         # Открываем URL
#         driver.get(url)

#     except WebDriverException as e:
#         # Логируем ошибку, если страница не открывается


# # Закрываем веб-драйвер и завершаем сессию работы браузера
# driver.quit()



#_____________________________
# Импортируем библиотеки для логирования и работы с веб-браузером
import logging
from selenium import webdriver
from selenium.common.exceptions import WebDriverException

# Настраиваем модуль логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
logger = logging.getLogger(__name__)

# Создаем экземпляр веб-драйвера для браузера Chrome
driver = webdriver.Chrome()

# Список URL для открытия
urls_to_open = [
    "https://www.example.com",
    "https://www.nonexistentwebsite.com",
    "https://www.python.org"
]

# Открываем каждую страницу из списка
for url in urls_to_open:
    try:
        # Открываем URL
        driver.get(url)
        logger.info(f"Успешно открыта страница {url}")
    except WebDriverException as e:
        # Логируем ошибку, если страница не открывается
        logger.error(f"Ошибка при открытии страницы {url}: {e}")

# Закрываем веб-драйвер и завершаем сессию работы браузера
driver.quit()
