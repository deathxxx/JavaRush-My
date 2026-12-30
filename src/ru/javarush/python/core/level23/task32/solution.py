# import json
#
# from bs4 import BeautifulSoup
#
# # Путь к HTML-файлу, который будем анализировать
# file_path = "example.html"  # Укажите путь к вашему HTML-файлу

# Открываем HTML-файл и читаем его содержимое


# Создаем объект BeautifulSoup


# Извлекаем данные из таблицы


# Извлекаем данные из списка


# Сравниваем и получаем общее множество


# Выводим результат



#_____________________________
import json

from bs4 import BeautifulSoup

# Путь к HTML-файлу, который будем анализировать
file_path = "example.html"  # Укажите путь к вашему HTML-файлу

# Открываем HTML-файл и читаем его содержимое
with open(file_path, 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Извлекаем данные из таблицы (список сохраняет порядок строк)
table_fruits = [row.find('td').text.strip() for row in soup.find_all('tr')[1:]]

# Извлекаем данные из списка
list_fruits = {li.text.strip() for li in soup.find_all('ul')[0].find_all('li')}

# Сравниваем и получаем общее множество в порядке строк таблицы
common_fruits = [fruit for fruit in table_fruits if fruit in list_fruits]

# Выводим результат в виде массива: ["Яблоко", "Банан"]
print(json.dumps(common_fruits, ensure_ascii=False))
