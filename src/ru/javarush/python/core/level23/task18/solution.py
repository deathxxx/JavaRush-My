# from bs4 import BeautifulSoup

# Загрузка HTML-файла


# Создание объекта BeautifulSoup


# Использование CSS-селектора для поиска всех элементов <a> внутри элемента с классом "navigation"


# Извлечение и вывод ссылок



#_____________________________
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создание объекта BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Использование CSS-селектора для поиска всех элементов <a> внутри элемента с классом "navigation"
navigation_links = soup.select('.navigation a')

# Извлечение и вывод ссылок
for link in navigation_links:
    print(link.get('href'))
