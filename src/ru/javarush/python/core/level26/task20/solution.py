# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait
# import logging

# # Настройка логирования
# logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# # Swag Labs — учебный интернет-магазин для отработки автоматизации в браузере.
# # Демо-учетная запись указана прямо на его главной странице.
# BASE_URL = "https://www.saucedemo.com/"
# USERNAME = "standard_user"
# PASSWORD = "secret_sauce"
# WAIT_SECONDS = 10

# # Функция для инициализации WebDriver
# def initialize_driver():
#     logging.info("Initializing the WebDriver.")
#     options = webdriver.ChromeOptions()
#     # Пароль демо-учетной записи общеизвестен: Chrome после входа показывает окно
#     # "пароль найден в утечке", и оно перехватывает клики по странице
#     options.add_experimental_option("prefs", {"profile.password_manager_leak_detection": False})
#     return webdriver.Chrome(options=options)

# # Функция для открытия главной страницы сайта
# def open_home_page(driver):
#     logging.info("Opening the home page: %s", BASE_URL)
#     driver.get(BASE_URL)

# # Функция для выполнения входа в аккаунт (форма входа находится на главной странице)
# def log_in(driver, username, password):
#     logging.info("Logging in as %s.", username)
#     wait = WebDriverWait(driver, WAIT_SECONDS)
#     wait.until(EC.visibility_of_element_located((By.ID, "user-name"))).send_keys(username)
#     driver.find_element(By.ID, "password").send_keys(password)
#     driver.find_element(By.ID, "login-button").click()

#     # После входа сайт открывает каталог, при неверных данных остается на форме с сообщением
#     wait.until(EC.any_of(
#         EC.url_contains("inventory.html"),
#         EC.visibility_of_element_located((By.CSS_SELECTOR, "[data-test='error']")),
#     ))
#     errors = driver.find_elements(By.CSS_SELECTOR, "[data-test='error']")
#     if errors:
#         raise RuntimeError(f"Login failed: {errors[0].text}")
#     logging.info("Logged in successfully.")

# # Функция для перехода в каталог товаров
# def navigate_to_catalog(driver):
#     logging.info("Navigating to the product catalog.")
#     driver.get(BASE_URL + "inventory.html")
#     WebDriverWait(driver, WAIT_SECONDS).until(
#         EC.visibility_of_element_located((By.CLASS_NAME, "inventory_item"))
#     )

# # Функция для добавления товара в корзину
# def add_first_item_to_cart(driver):
#     first_item = driver.find_element(By.CLASS_NAME, "inventory_item")
#     item_name = first_item.find_element(By.CLASS_NAME, "inventory_item_name").text
#     logging.info("Adding the first item to the cart: %s.", item_name)
#     first_item.find_element(By.CSS_SELECTOR, "button[data-test^='add-to-cart']").click()

#     # Счетчик на значке корзины подтверждает, что товар добавлен
#     badge = WebDriverWait(driver, WAIT_SECONDS).until(
#         EC.visibility_of_element_located((By.CLASS_NAME, "shopping_cart_badge"))
#     )
#     logging.info("Items in the cart: %s.", badge.text)
#     return item_name

# # Функция для перехода на страницу корзины
# def navigate_to_cart(driver, item_name):
#     logging.info("Navigating to the cart page.")
#     driver.get(BASE_URL + "cart.html")
#     cart_items = WebDriverWait(driver, WAIT_SECONDS).until(
#         EC.visibility_of_all_elements_located((By.CLASS_NAME, "inventory_item_name"))
#     )
#     names = [item.text for item in cart_items]
#     if item_name not in names:
#         raise RuntimeError(f"The item {item_name} is not in the cart.")
#     logging.info("The cart contains: %s.", ", ".join(names))

# # Функция для оформления покупки: данные покупателя, проверка заказа и подтверждение
# def complete_checkout(driver, first_name, last_name, postal_code):
#     wait = WebDriverWait(driver, WAIT_SECONDS)
#     logging.info("Starting checkout.")
#     wait.until(EC.element_to_be_clickable((By.ID, "checkout"))).click()

#     logging.info("Filling in the customer information.")
#     wait.until(EC.visibility_of_element_located((By.ID, "first-name"))).send_keys(first_name)
#     driver.find_element(By.ID, "last-name").send_keys(last_name)
#     driver.find_element(By.ID, "postal-code").send_keys(postal_code)
#     driver.find_element(By.ID, "continue").click()

#     total = wait.until(EC.visibility_of_element_located((By.CLASS_NAME, "summary_total_label"))).text
#     logging.info("Order overview: %s. Finishing the order.", total)
#     driver.find_element(By.ID, "finish").click()

#     # Покупка завершена, когда сайт показывает подтверждение заказа
#     confirmation = wait.until(EC.visibility_of_element_located((By.CLASS_NAME, "complete-header"))).text
#     logging.info("Purchase completed: %s", confirmation)

# # Основная функция для выполнения сценария покупки
# def main():





# main()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait
import logging

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# Swag Labs — учебный интернет-магазин для отработки автоматизации в браузере.
# Демо-учетная запись указана прямо на его главной странице.
BASE_URL = "https://www.saucedemo.com/"
USERNAME = "standard_user"
PASSWORD = "secret_sauce"
WAIT_SECONDS = 10

# Функция для инициализации WebDriver
def initialize_driver():
    logging.info("Initializing the WebDriver.")
    options = webdriver.ChromeOptions()
    # Пароль демо-учетной записи общеизвестен: Chrome после входа показывает окно
    # "пароль найден в утечке", и оно перехватывает клики по странице
    options.add_experimental_option("prefs", {"profile.password_manager_leak_detection": False})
    return webdriver.Chrome(options=options)

# Функция для открытия главной страницы сайта
def open_home_page(driver):
    logging.info("Opening the home page: %s", BASE_URL)
    driver.get(BASE_URL)

# Функция для выполнения входа в аккаунт (форма входа находится на главной странице)
def log_in(driver, username, password):
    logging.info("Logging in as %s.", username)
    wait = WebDriverWait(driver, WAIT_SECONDS)
    wait.until(EC.visibility_of_element_located((By.ID, "user-name"))).send_keys(username)
    driver.find_element(By.ID, "password").send_keys(password)
    driver.find_element(By.ID, "login-button").click()

    # После входа сайт открывает каталог, при неверных данных остается на форме с сообщением
    wait.until(EC.any_of(
        EC.url_contains("inventory.html"),
        EC.visibility_of_element_located((By.CSS_SELECTOR, "[data-test='error']")),
    ))
    errors = driver.find_elements(By.CSS_SELECTOR, "[data-test='error']")
    if errors:
        raise RuntimeError(f"Login failed: {errors[0].text}")
    logging.info("Logged in successfully.")

# Функция для перехода в каталог товаров
def navigate_to_catalog(driver):
    logging.info("Navigating to the product catalog.")
    driver.get(BASE_URL + "inventory.html")
    WebDriverWait(driver, WAIT_SECONDS).until(
        EC.visibility_of_element_located((By.CLASS_NAME, "inventory_item"))
    )

# Функция для добавления товара в корзину
def add_first_item_to_cart(driver):
    first_item = driver.find_element(By.CLASS_NAME, "inventory_item")
    item_name = first_item.find_element(By.CLASS_NAME, "inventory_item_name").text
    logging.info("Adding the first item to the cart: %s.", item_name)
    first_item.find_element(By.CSS_SELECTOR, "button[data-test^='add-to-cart']").click()

    # Счетчик на значке корзины подтверждает, что товар добавлен
    badge = WebDriverWait(driver, WAIT_SECONDS).until(
        EC.visibility_of_element_located((By.CLASS_NAME, "shopping_cart_badge"))
    )
    logging.info("Items in the cart: %s.", badge.text)
    return item_name

# Функция для перехода на страницу корзины
def navigate_to_cart(driver, item_name):
    logging.info("Navigating to the cart page.")
    driver.get(BASE_URL + "cart.html")
    cart_items = WebDriverWait(driver, WAIT_SECONDS).until(
        EC.visibility_of_all_elements_located((By.CLASS_NAME, "inventory_item_name"))
    )
    names = [item.text for item in cart_items]
    if item_name not in names:
        raise RuntimeError(f"The item {item_name} is not in the cart.")
    logging.info("The cart contains: %s.", ", ".join(names))

# Функция для оформления покупки: данные покупателя, проверка заказа и подтверждение
def complete_checkout(driver, first_name, last_name, postal_code):
    wait = WebDriverWait(driver, WAIT_SECONDS)
    logging.info("Starting checkout.")
    wait.until(EC.element_to_be_clickable((By.ID, "checkout"))).click()

    logging.info("Filling in the customer information.")
    wait.until(EC.visibility_of_element_located((By.ID, "first-name"))).send_keys(first_name)
    driver.find_element(By.ID, "last-name").send_keys(last_name)
    driver.find_element(By.ID, "postal-code").send_keys(postal_code)
    driver.find_element(By.ID, "continue").click()

    total = wait.until(EC.visibility_of_element_located((By.CLASS_NAME, "summary_total_label"))).text
    logging.info("Order overview: %s. Finishing the order.", total)
    driver.find_element(By.ID, "finish").click()

    # Покупка завершена, когда сайт показывает подтверждение заказа
    confirmation = wait.until(EC.visibility_of_element_located((By.CLASS_NAME, "complete-header"))).text
    logging.info("Purchase completed: %s", confirmation)

# Основная функция для выполнения сценария покупки
def main():
    driver = initialize_driver()

    try:
        open_home_page(driver)
        log_in(driver, USERNAME, PASSWORD)

        navigate_to_catalog(driver)
        item_name = add_first_item_to_cart(driver)

        navigate_to_cart(driver, item_name)
        complete_checkout(driver, "Ivan", "Petrov", "101000")
    except Exception:
        logging.exception("The purchase was not completed.")
    finally:
        driver.quit()
        logging.info("Browser closed.")

main()
