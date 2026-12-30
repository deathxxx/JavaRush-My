# import time

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие веб-страницы
# driver.get("https://example.com/products")

# # Необходимо немного подождать, чтобы страница полностью загрузилась
# time.sleep(3)

# # Поиск таблицы с классом "product-table"


# # Поиск всех строк таблицы


# for row in rows:
#     # Поиск ячеек в строке

#         # Извлечение названия и цены товара

#         # Форматированный вывод


# # Закрытие браузера



#_____________________________
import time

from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие веб-страницы
driver.get("https://example.com/products")

# Необходимо немного подождать, чтобы страница полностью загрузилась
time.sleep(3)

# Поиск таблицы с классом "product-table"
products_table = driver.find_element(By.CLASS_NAME, "product-table")

# Поиск всех строк таблицы
rows = products_table.find_elements(By.CSS_SELECTOR, "tr")

for row in rows:
    # Поиск ячеек в строке
    cells = row.find_elements(By.CSS_SELECTOR, "td")
    if len(cells) >= 2:
        # Извлечение названия и цены товара
        name = cells[0].text
        price = cells[1].text
        # Форматированный вывод
        print(f"Product: {name}, Price: {price}")

# Закрытие браузера
driver.quit()
