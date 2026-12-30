# from pathlib import Path

# from selenium import webdriver
# from selenium.common.exceptions import TimeoutException
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC

# # Путь к HTML-странице: файл index.html лежит рядом со скриптом
# page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Загружаем локальный HTML файл
#     driver.get(page_url)

#     # Явное ожидание появления кнопки с ID 'submit'
#                                                              # Задаем время ожидания (до 10 секунд), кнопка появляется через 5
#                                                              # Ждем, пока кнопка появится и станет доступной

#     # Кликаем по кнопке, как только она становится доступной


# except TimeoutException:
#     # Кнопка так и не появилась за время ожидания — сообщаем об этом без падения
#     pass

# finally:
#     # Закрываем браузер и завершаем сессию WebDriver
#     pass



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.common.exceptions import TimeoutException
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# Путь к HTML-странице: файл index.html лежит рядом со скриптом
page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Загружаем локальный HTML файл
    driver.get(page_url)

    # Явное ожидание появления кнопки с ID 'submit'
    wait = WebDriverWait(driver, 10)  # Задаем время ожидания (до 10 секунд), кнопка появляется через 5
    button = wait.until(EC.element_to_be_clickable((By.ID, 'submit')))  # Ждем, пока кнопка появится и станет доступной

    # Кликаем по кнопке, как только она становится доступной
    button.click()
    print("Кнопка 'submit' появилась, клик выполнен")

except TimeoutException:
    # Кнопка так и не появилась за время ожидания — сообщаем об этом без падения
    print("Кнопка 'submit' не появилась за 10 секунд")

finally:
    # Закрываем браузер и завершаем сессию WebDriver
    driver.quit()
