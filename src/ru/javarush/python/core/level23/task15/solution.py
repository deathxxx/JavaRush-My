# from bs4 import BeautifulSoup
#
# # Загрузка HTML-файла
# with open('example.html', 'r', encoding='utf-8') as file:
#     html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML


# Извлечение текста из всех тегов <h1> и <h2>


# Выводим все заголовки и подзаголовки



#_____________________________
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML
soup = BeautifulSoup(html_content, 'html.parser')

# Извлечение текста из всех тегов <h1> и <h2>
headings = soup.find_all(['h1', 'h2'])

# Выводим все заголовки и подзаголовки
for heading in headings:
    print(heading.get_text())
