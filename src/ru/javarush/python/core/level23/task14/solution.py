# from bs4 import BeautifulSoup
#
# # Загрузка HTML-файла
# with open('example.html', 'r', encoding='utf-8') as file:
#     html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML


# Находим все теги <a> с классом link


# Извлекаем значения атрибутов href


# Вывод извлеченных ссылок



#_____________________________
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML
soup = BeautifulSoup(html_content, 'html.parser')

# Находим все теги <a> с классом link
links = soup.find_all('a', class_='link')

# Извлекаем значения атрибутов href
hrefs = [link['href'] for link in links]

# Вывод извлеченных ссылок
for href in hrefs:
    print(href)
