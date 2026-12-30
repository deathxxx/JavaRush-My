# from bs4 import BeautifulSoup
#
# # Загрузка HTML-файла
# with open('example.html', 'r', encoding='utf-8') as file:
#     html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML-документа


# Извлекаем все элементы <li> из документа


# Выводим текст всех найденных элементов <li>



#_____________________________
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML-документа
soup = BeautifulSoup(html_content, 'html.parser')

# Извлекаем все элементы <li> из документа
li_elements = soup.find_all('li')

# Выводим текст всех найденных элементов <li>
for li in li_elements:
    print(li.get_text(strip=True))
