# # Импортируем библиотеки для логирования и работы с веб-драйвером
# import logging
# from selenium import webdriver
# from selenium.common.exceptions import WebDriverException

# # Настройка логирования
# logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
# logger = logging.getLogger(__name__)

# # Драйвера еще нет: если он не создастся, закрывать будет нечего


# # Логируем начало инициализации веб-драйвера


# try:
#     # Создаем экземпляр драйвера браузера
#     driver = webdriver.Chrome()


#     # Открытие страницы python.org

#     driver.get("https://www.python.org")

#     # Извлечение и логирование заголовка страницы
#     title = driver.title


#     # Сюда доходим, только если все этапы прошли без ошибок


# # Обработка ошибок веб-драйвера
# except WebDriverException as e:


# # Обработка других ошибок
# except Exception as e:


# # Закрытие веб-драйвера и логирование завершения работы скрипта
# finally:





#_____________________________
# Импортируем библиотеки для логирования и работы с веб-драйвером
import logging
from selenium import webdriver
from selenium.common.exceptions import WebDriverException

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')
logger = logging.getLogger(__name__)

# Драйвера еще нет: если он не создастся, закрывать будет нечего
driver = None

# Логируем начало инициализации веб-драйвера
logger.info("Инициализация веб-драйвера")

try:
    # Создаем экземпляр драйвера браузера
    driver = webdriver.Chrome()
    logger.info("Веб-драйвер успешно инициализирован")

    # Открытие страницы python.org
    logger.info("Открытие страницы python.org")
    driver.get("https://www.python.org")

    # Извлечение и логирование заголовка страницы
    title = driver.title
    logger.info(f"Заголовок страницы: {title}")

    # Сюда доходим, только если все этапы прошли без ошибок
    logger.info("Скрипт успешно завершил работу")

# Обработка ошибок веб-драйвера
except WebDriverException as e:
    logger.error(f"Ошибка веб-драйвера: {e}")

# Обработка других ошибок
except Exception as e:
    logger.error(f"Произошла ошибка: {e}")

# Закрытие веб-драйвера и логирование завершения работы скрипта
finally:
    if driver is not None:
        logger.info("Закрытие веб-драйвера")
        try:
            driver.quit()
            logger.info("Веб-драйвер закрыт")
        except Exception as e:
            logger.error(f"Ошибка при закрытии веб-драйвера: {e}")
    else:
        logger.info("Веб-драйвер не был создан, закрывать нечего")
    logger.info("Скрипт завершил выполнение")
