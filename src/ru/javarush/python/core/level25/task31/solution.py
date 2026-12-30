# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу
# driver.get('https://the-internet.herokuapp.com/tables')

# # Находим таблицу по заданному идентификатору (на этой странице — table1)


# # Извлекаем все строки таблицы


# for row in rows:
#     # Извлекаем все ячейки текущей строки: и заголовочные <th>, и обычные <td>



#         # Извлекаем текст ячейки


#         # Извлекаем значение атрибута 'data-id', если он присутствует


#         # Формируем строку вывода


# # Закрываем драйвер



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу
driver.get('https://the-internet.herokuapp.com/tables')

# Находим таблицу по заданному идентификатору
table = driver.find_element(By.ID, 'table1')

# Извлекаем все строки таблицы
rows = table.find_elements(By.TAG_NAME, 'tr')

for row in rows:
    # Извлекаем все ячейки текущей строки: и заголовочные <th>, и обычные <td>
    cells = row.find_elements(By.CSS_SELECTOR, 'th, td')

    for cell in cells:
        # Извлекаем текст ячейки
        cell_text = cell.text

        # Извлекаем значение атрибута 'data-id': None означает, что атрибута нет,
        # а пустая строка — что атрибут есть, но его значение пустое
        data_id = cell.get_attribute('data-id')

        # Формируем строку вывода
        if data_id is not None:
            print(f'{cell_text} - data-id: {data_id}')
        else:
            print(f'{cell_text} - data-id: отсутствует')

# Закрываем драйвер
driver.quit()
