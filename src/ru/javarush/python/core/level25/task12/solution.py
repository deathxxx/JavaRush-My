# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Переходим на главную страницу поисковой системы DuckDuckGo
# # (Google браузеру под управлением Selenium часто показывает вместо результатов проверку «я не робот»)
# driver.get("https://duckduckgo.com")

# # Находим текстовое поле поиска по его имени (атрибут name="q")
# search_box = driver.find_element(By.NAME, "q")

# # Вводим запрос "Selenium Python" в текстовое поле


# # Находим кнопку поиска (кнопку отправки формы) и нажимаем на нее
# search_button = driver.find_element(By.CSS_SELECTOR, "button[type='submit']")
# search_button.click()

# # Ждем, пока откроется страница результатов: ее заголовок содержит текст запроса
# WebDriverWait(driver, 10).until(EC.title_contains("Selenium Python"))

# # Извлекаем заголовок страницы результатов поиска


# # Выводим заголовок в консоль


# # Закрываем браузер




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Переходим на главную страницу поисковой системы DuckDuckGo
# (Google браузеру под управлением Selenium часто показывает вместо результатов проверку «я не робот»)
driver.get("https://duckduckgo.com")

# Находим текстовое поле поиска по его имени (атрибут name="q")
search_box = driver.find_element(By.NAME, "q")

# Вводим запрос "Selenium Python" в текстовое поле
search_box.send_keys("Selenium Python")

# Находим кнопку поиска (кнопку отправки формы) и нажимаем на нее
search_button = driver.find_element(By.CSS_SELECTOR, "button[type='submit']")
search_button.click()

# Ждем, пока откроется страница результатов: ее заголовок содержит текст запроса
WebDriverWait(driver, 10).until(EC.title_contains("Selenium Python"))

# Извлекаем заголовок страницы результатов поиска
title = driver.title

# Выводим заголовок в консоль
print(title)

# Закрываем браузер
driver.quit()
