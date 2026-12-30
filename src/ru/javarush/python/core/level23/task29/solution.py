# from bs4 import BeautifulSoup
#
# # Путь к HTML-файлу, который будем анализировать
# file_path = "example.html"  # Укажите путь к вашему HTML-файлу

# Открываем HTML-файл и читаем его содержимое


# Создание объекта BeautifulSoup


# Извлечение заголовков таблицы


# Вывод заголовков на экран



#_____________________________
from bs4 import BeautifulSoup

# Путь к HTML-файлу, который будем анализировать
file_path = "example.html"  # Укажите путь к вашему HTML-файлу

# Открываем HTML-файл и читаем его содержимое
with open(file_path, 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создание объекта BeautifulSoup
soup = BeautifulSoup(html_content, "html.parser")

# Извлечение заголовков таблицы
headers = [th.text for th in soup.find_all('th')]

# Вывод заголовков на экран
print(headers)
