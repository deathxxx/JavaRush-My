# Импортируем библиотеку BeautifulSoup для парсинга HTML
# from bs4 import BeautifulSoup

# Открываем HTML-файл и читаем его содержимое


# Создаем объект BeautifulSoup для парсинга HTML-контента


# Находим все теги <a> в HTML-коде


# Извлекаем ссылки из каждого тега <a>, получая значения атрибута href


# Выводим каждую ссылку на новой строке




#_____________________________
# Импортируем библиотеку BeautifulSoup для парсинга HTML
from bs4 import BeautifulSoup

# Открываем HTML-файл и читаем его содержимое
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML-контента
soup = BeautifulSoup(html_content, 'html.parser')

# Находим все теги <a> в HTML-коде
a_tags = soup.find_all('a')

# Извлекаем ссылки из каждого тега <a>, получая значения атрибута href
links = [a.get('href') for a in a_tags if a.get('href')]

# Выводим каждую ссылку на новой строке
for link in links:
    print(link)
