from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.common.keys import Keys
import time

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Переходим на сайт google.com
driver.get("https://www.google.com")

# Находим поле ввода поискового запроса
search_box = driver.find_element(By.NAME, "q")

# Вводим текст "Selenium automation" в строку поиска
search_box.send_keys("Selenium automation")

# Имитируем нажатие клавиши Enter для выполнения поиска
search_box.send_keys(Keys.RETURN)

# Даем немного времени для загрузки результатов поиска
time.sleep(2)

# Находим первую ссылку из результатов поиска
first_link = driver.find_element(By.CSS_SELECTOR, "a:has(h3)")
url = first_link.get_attribute("href")
print(url)

# Закрываем браузер
driver.quit()

# Это демонстрационный пример.
# Примерно так будет выглядеть код работы с Selenium
# Просто сдайте его на проверку.
