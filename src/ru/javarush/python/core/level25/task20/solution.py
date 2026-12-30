# from selenium import webdriver
# from selenium.webdriver.common.by import By
# import time

# # Создаем веб-драйвер для работы с браузером
# driver = webdriver.Chrome()

# # Открываем веб-страницу
# driver.get("https://example.com/products")

# # Извлечение данных с использованием XPath
# start_xpath = time.time()
# products_xpath = driver.find_elements(By.XPATH, "//table[@class='product-table']//tr")
# xpath_results = []
# for product in products_xpath[1:]:  # Пропуская заголовок таблицы
#     name = product.find_element(By.XPATH, "./td[1]").text
#     price = product.find_element(By.XPATH, "./td[2]").text
#     xpath_results.append(f"Product: {name}, Price: {price}")
# end_xpath = time.time()

# # Извлечение данных с использованием CSS-селекторов
# start_css = time.time()
# products_css = driver.find_elements(By.CSS_SELECTOR, "???")
# css_results = []
# for product in products_css[1:]:  # Пропуская заголовок таблицы
#     name = product.find_element(By.CSS_SELECTOR, "???").text
#     price = product.find_element(By.CSS_SELECTOR, "???").text
#     css_results.append(f"Product: {name}, Price: {price}")
# end_css = time.time()

# # Измерение и вывод времени выполнения
# xpath_time = end_xpath - start_xpath
# css_time = end_css - start_css
# print(f"XPath Time: {xpath_time:.4f} seconds")
# print(f"CSS Selector Time: {css_time:.4f} seconds")

# # Вывод списка всех товаров на экран
# print("\nProducts extracted using XPath:")
# for item in xpath_results:
#     print(item)

# print("\nProducts extracted using CSS Selectors:")
# for item in css_results:
#     print(item)

# # Закрываем браузер
# driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
import time

# Создаем веб-драйвер для работы с браузером
driver = webdriver.Chrome()

# Открываем веб-страницу
driver.get("https://example.com/products")

# Извлечение данных с использованием XPath
start_xpath = time.time()
products_xpath = driver.find_elements(By.XPATH, "//table[@class='product-table']//tr")
xpath_results = []
for product in products_xpath[1:]:  # Пропуская заголовок таблицы
    name = product.find_element(By.XPATH, "./td[1]").text
    price = product.find_element(By.XPATH, "./td[2]").text
    xpath_results.append(f"Product: {name}, Price: {price}")
end_xpath = time.time()

# Извлечение данных с использованием CSS-селекторов
start_css = time.time()
products_css = driver.find_elements(By.CSS_SELECTOR, "table.product-table tr")
css_results = []
for product in products_css[1:]:  # Пропуская заголовок таблицы
    name = product.find_element(By.CSS_SELECTOR, "td:nth-child(1)").text
    price = product.find_element(By.CSS_SELECTOR, "td:nth-child(2)").text
    css_results.append(f"Product: {name}, Price: {price}")
end_css = time.time()

# Измерение и вывод времени выполнения
xpath_time = end_xpath - start_xpath
css_time = end_css - start_css
print(f"XPath Time: {xpath_time:.4f} seconds")
print(f"CSS Selector Time: {css_time:.4f} seconds")

# Вывод списка всех товаров на экран
print("\nProducts extracted using XPath:")
for item in xpath_results:
    print(item)

print("\nProducts extracted using CSS Selectors:")
for item in css_results:
    print(item)

# Закрываем браузер
driver.quit()
