# from selenium import webdriver
# from selenium.webdriver.common.by import By
# import time

# # Инициализируем Chrome-драйвер
# driver = webdriver.Chrome()

# # Открываем URL
# driver.get("https://example.com/products")

# # Создаем множество для хранения уникальных продуктов
# products = set()
# last_height = driver.execute_script("return document.body.scrollHeight")

# # Бесконечный цикл для скроллинга и поиска продуктов
# while True:
#     # Извлекаем элементы с именами и ценами продуктов


#     # Добавляем найденные продукты во множество, избегая дублирования

#     # Скроллим страницу вниз


#     # Ждем, чтобы новые продукты могли загрузиться


#     # Проверяем, изменился ли высота страницы после скроллинга

#          # Останавливаемся, если высота страницы не изменилась


# # Выводим результаты


# # Закрываем браузер
# driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
import time

# Инициализируем Chrome-драйвер
driver = webdriver.Chrome()

# Открываем URL
driver.get("https://example.com/products")

# Создаем множество для хранения уникальных продуктов
products = set()
last_height = driver.execute_script("return document.body.scrollHeight")

# Бесконечный цикл для скроллинга и поиска продуктов
while True:
    # Извлекаем элементы с именами и ценами продуктов
    names = driver.find_elements(By.CLASS_NAME, "product-name")
    prices = driver.find_elements(By.CLASS_NAME, "product-price")

    # Добавляем найденные продукты во множество, избегая дублирования
    for name, price in zip(names, prices):
        product = (name.text, price.text)
        products.add(product)

    # Скроллим страницу вниз
    driver.execute_script("window.scrollTo(0, document.body.scrollHeight);")

    # Ждем, чтобы новые продукты могли загрузиться
    time.sleep(2)

    # Проверяем, изменился ли высота страницы после скроллинга
    new_height = driver.execute_script("return document.body.scrollHeight")
    if new_height == last_height:
        break  # Останавливаемся, если высота страницы не изменилась
    last_height = new_height

# Выводим результаты
for name, price in products:
    print(f"Название продукта: {name}, Цена: {price}")

# Закрываем браузер
driver.quit()
