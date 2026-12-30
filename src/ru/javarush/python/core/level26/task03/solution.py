# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.chrome.service import Service
# from selenium.webdriver.common.keys import Keys
# from webdriver_manager.chrome import ChromeDriverManager
# import time
# from pathlib import Path

# # Локальная страница с формой лежит рядом со скриптом: form_page.html
# page_url = (Path(__file__).resolve().parent / "form_page.html").as_uri()

# # Настройка драйвера Chrome
# service = Service(ChromeDriverManager().install())
# driver = webdriver.Chrome(service=service)

# try:
#     # Открытие локальной HTML-страницы


#     # Поиск полей формы


#     # Заполнение формы


#     # Имитирование нажатия кнопки "Submit"


#     # Небольшая задержка, чтобы увидеть результат


# finally:
#     # Закрытие браузера
#     driver.quit()



#_____________________________
import time
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.chrome.service import Service
from selenium.webdriver.common.by import By
from webdriver_manager.chrome import ChromeDriverManager

# Локальная страница с формой лежит рядом со скриптом: form_page.html
page_url = (Path(__file__).resolve().parent / "form_page.html").as_uri()

# Настройка драйвера Chrome
service = Service(ChromeDriverManager().install())
driver = webdriver.Chrome(service=service)

try:
    # Открытие локальной HTML-страницы
    driver.get(page_url)

    # Поиск полей формы
    name_input = driver.find_element(By.NAME, "name")
    email_input = driver.find_element(By.NAME, "email")
    submit_button = driver.find_element(By.NAME, "submit")

    # Заполнение формы
    name_input.send_keys("Ваше имя")
    email_input.send_keys("example@example.com")

    # Имитирование нажатия кнопки "Submit"
    submit_button.click()

    # Небольшая задержка, чтобы увидеть результат
    time.sleep(2)

finally:
    # Закрытие браузера
    driver.quit()
