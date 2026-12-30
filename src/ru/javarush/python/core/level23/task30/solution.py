# from bs4 import BeautifulSoup
#
# # Путь к HTML-файлу, который будем анализировать
# file_path = "example.html"  # Укажите путь к вашему HTML-файлу
#
# # Открываем HTML-файл и читаем его содержимое
# with open(file_path, 'r', encoding='utf-8') as file:
#     html_content = file.read()

# Создание объекта BeautifulSoup


# Находим контейнер <ul> и извлекаем элементы списка <li> внутри него


# Формирование списка Python из текста элементов


# Вывод результата



#_____________________________
from bs4 import BeautifulSoup

# Путь к HTML-файлу, который будем анализировать
file_path = "example.html"  # Укажите путь к вашему HTML-файлу

# Открываем HTML-файл и читаем его содержимое
with open(file_path, 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создание объекта BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Находим контейнер <ul> и извлекаем элементы списка <li> внутри него
ul = soup.find('ul')
list_items = ul.find_all('li')

# Формирование списка Python из текста элементов
fruits = [item.get_text() for item in list_items]

# Вывод результата
print(fruits)
