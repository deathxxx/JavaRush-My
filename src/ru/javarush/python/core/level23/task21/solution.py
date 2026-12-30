# from bs4 import BeautifulSoup

# Загружаем HTML с локального файла 'example.html'


# Создаем объект BeautifulSoup для анализа HTML


# Извлекаем текст из первого тега <h1>



#_____________________________
from bs4 import BeautifulSoup

# Загружаем HTML с локального файла 'example.html'
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для анализа HTML
soup = BeautifulSoup(html_content, 'html.parser')

# Извлекаем текст из первого тега <h1>
h1_tag = soup.find('h1')
if h1_tag:
    print(h1_tag.text)
else:
    print("Тег <h1> не найден.")
