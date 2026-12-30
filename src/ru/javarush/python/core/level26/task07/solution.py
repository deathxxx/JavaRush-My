# import time
# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Откройте веб-страницу с таблицей
# driver.get("https://www.wikipedia.org")

# # Подождите некоторое время, чтобы страница полностью загрузилась


# # Найдите таблицу по идентификатору


# # Извлеките все строки таблицы


# # Закройте драйвер




#_____________________________
import time
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Откройте веб-страницу с таблицей
url = "https://en.wikipedia.org/wiki/List_of_highest-grossing_films"
driver.get(url)

# Подождите некоторое время, чтобы страница полностью загрузилась
time.sleep(3)

# Найдите таблицу по идентификатору
table_id = 'Highest-grossing_films'
element = driver.find_element(By.ID, table_id)
if element.tag_name == 'table':
    table = element
else:
    # На Википедии этот идентификатор носит заголовок раздела (h2),
    # а сама таблица идет в разделе первой после него
    table = element.find_element(By.XPATH, 'following::table[1]')

# Извлеките все строки таблицы
rows = table.find_elements(By.TAG_NAME, 'tr')

for row in rows:
    # Извлеките все ячейки в строке: и обычные (td), и заголовочные (th)
    cells = row.find_elements(By.XPATH, './td | ./th')

    for cell in cells:
        # Получите текст ячейки
        cell_text = cell.text
        # Проверьте наличие атрибута 'data-sort-value':
        # get_attribute возвращает None, только если атрибута у ячейки нет
        data_sort_value = cell.get_attribute('data-sort-value')

        # Форматируйте вывод в соответствии с наличием атрибута 'data-sort-value'
        # (атрибут с пустым значением тоже присутствует)
        if data_sort_value is not None:
            print(f"{cell_text} - data-sort-value: {data_sort_value}")
        else:
            print(cell_text)

# Закройте драйвер
driver.quit()
