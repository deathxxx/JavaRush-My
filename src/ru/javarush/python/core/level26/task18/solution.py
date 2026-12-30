# import logging
# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.chrome.service import Service as ChromeService
# from webdriver_manager.chrome import ChromeDriverManager
# from selenium.common.exceptions import WebDriverException

# # Настройка логирования


# # URL и данные для авторизации
# url = 'https://example.com/login'
# username = 'test_user'
# password = 'test_password'

# def setup_driver():
#     """Устанавливает и настраивает ChromeDriver."""
#     try:
#         service = ChromeService(ChromeDriverManager().install())
#         driver = webdriver.Chrome(service=service)

#         return driver
#     except WebDriverException as e:
#         logging.error("Ошибка при инициализации ChromeDriver: %s", e)
#         return None

# def login(driver, url, username, password):
#     """Выполняет авторизацию на сайте."""
#     try:
#         # Открытие страницы авторизации
#         driver.get(url)


#         # Ввод логина
#         username_field = driver.find_element(By.NAME, "username")  # Используем NAME как пример, адаптируйте к странице
#         username_field.send_keys(username)


#         # Ввод пароля
#         password_field = driver.find_element(By.NAME, "password")  # Используем NAME как пример, адаптируйте к странице
#         password_field.send_keys(password)


#         # Нажатие на кнопку входа
#         login_button = driver.find_element(By.XPATH, "//button[@type='submit']")  # Предполагаем, что это кнопка входа
#         login_button.click()


#     except WebDriverException as e:


# driver = setup_driver()
# if driver:
#     login(driver, url, username, password)
#     driver.quit()

# else:



#_____________________________
import logging
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.chrome.service import Service as ChromeService
from webdriver_manager.chrome import ChromeDriverManager
from selenium.common.exceptions import WebDriverException

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# URL и данные для авторизации
url = 'https://example.com/login'
username = 'test_user'
password = 'test_password'

def setup_driver():
    """Устанавливает и настраивает ChromeDriver."""
    try:
        service = ChromeService(ChromeDriverManager().install())
        driver = webdriver.Chrome(service=service)
        logging.info("Веб-драйвер Chrome успешно инициализирован.")
        return driver
    except WebDriverException as e:
        logging.error("Ошибка при инициализации ChromeDriver: %s", e)
        return None

def login(driver, url, username, password):
    """Выполняет авторизацию на сайте."""
    try:
        # Открытие страницы авторизации
        driver.get(url)
        logging.info("Открыта страница: %s", url)

        # Ввод логина
        username_field = driver.find_element(By.NAME, "username")  # Используем NAME как пример, адаптируйте к странице
        username_field.send_keys(username)
        logging.info("Введен логин: %s", username)

        # Ввод пароля
        password_field = driver.find_element(By.NAME, "password")  # Используем NAME как пример, адаптируйте к странице
        password_field.send_keys(password)
        logging.info("Введен пароль.")

        # Нажатие на кнопку входа
        login_button = driver.find_element(By.XPATH, "//button[@type='submit']")  # Предполагаем, что это кнопка входа
        login_button.click()
        logging.info("Нажата кнопка для входа на сайт.")

    except WebDriverException as e:
        logging.error("Ошибка при выполнении авторизации: %s", e)

driver = setup_driver()
if driver:
    login(driver, url, username, password)
    driver.quit()
    logging.info("Веб-драйвер закрыт.")
else:
    logging.error("Не удалось инициализировать веб-драйвер.")
