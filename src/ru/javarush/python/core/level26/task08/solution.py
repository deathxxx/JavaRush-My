# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC
# import csv

# # Динамическая страница лежит рядом со скриптом: dynamic_page.html добавляет элементы
# # с классом dynamic-content по одному, а когда добавит последний — убирает индикатор #loading
# page_url = (Path(__file__).resolve().parent / 'dynamic_page.html').as_uri()

# # Инициализируем WebDriver для браузера Chrome
# driver = webdriver.Chrome()

# # Открываем целевую веб-страницу
# driver.get(page_url)

# # Ждем, пока все элементы с классом 'dynamic-content' станут доступны на странице


# # Собираем данные из элементов


# # Сохраняем данные в CSV-файл


# # Закрываем WebDriver
# driver.quit()



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
import csv

# Динамическая страница лежит рядом со скриптом: dynamic_page.html добавляет элементы
# с классом dynamic-content по одному, а когда добавит последний — убирает индикатор #loading
page_url = (Path(__file__).resolve().parent / 'dynamic_page.html').as_uri()

# Инициализируем WebDriver для браузера Chrome
driver = webdriver.Chrome()

# Открываем целевую веб-страницу
driver.get(page_url)

# Ждем, пока все элементы с классом 'dynamic-content' станут доступны на странице.
# Одного presence_of_all_elements_located мало: оно срабатывает, как только появился
# первый элемент. Поэтому ждем сразу двух условий: индикатор загрузки исчез
# (значит, добавлены все элементы) и элементы с классом dynamic-content есть в DOM.
# all_of возвращает результаты обоих условий, второй из них — список элементов.
_, elements = WebDriverWait(driver, 15).until(
    EC.all_of(
        EC.invisibility_of_element_located((By.ID, 'loading')),
        EC.presence_of_all_elements_located((By.CLASS_NAME, 'dynamic-content')),
    )
)

# Собираем данные из элементов
data = []
for element in elements:
    text = element.text  # Текст элемента
    data_type = element.get_attribute('data-type')  # Атрибут 'data-type'
    data.append((text, data_type))

# Сохраняем данные в CSV-файл
with open('output.csv', 'w', newline='', encoding='utf-8') as file:
    writer = csv.writer(file)
    writer.writerow(['Text', 'Data Type'])  # Записываем заголовок
    writer.writerows(data)  # Записываем собранные данные

# Закрываем WebDriver
driver.quit()
