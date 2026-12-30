# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC
# import csv

# # Динамическая страница лежит рядом со скриптом: dynamic_page.html добавляет элементы
# # с классом dynamic-content по одному, а когда добавит последний — убирает индикатор #loading
# page_url = (Path(__file__).resolve().parent / 'dynamic_page.html').as_uri()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу
# driver.get(page_url)

# # Ожидаем, пока элементы с классом dynamic-content не будут полностью загружены


# # Извлекаем данные из элементов


# # Сохраняем данные в CSV-файл


# # Закрываем веб-драйвер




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

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу
driver.get(page_url)

# Ожидаем, пока элементы с классом dynamic-content не будут полностью загружены.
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

# Извлекаем данные из элементов
data = []
for element in elements:
    text = element.text
    data_type = element.get_attribute('data-type')
    data.append((text, data_type))

# Сохраняем данные в CSV-файл
with open('extracted_data.csv', 'w', newline='', encoding='utf-8') as csvfile:
    csvwriter = csv.writer(csvfile)
    csvwriter.writerow(['Text', 'Data-Type'])  # Заголовки столбцов
    csvwriter.writerows(data)

# Закрываем веб-драйвер
driver.quit()
