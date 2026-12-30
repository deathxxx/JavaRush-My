# import requests
# from bs4 import BeautifulSoup
#
# # Загрузка HTML с помощью requests
# url = "http://example.com"
# response = requests.get(url)
# html_content = response.text
#
# # Анализ HTML с помощью BeautifulSoup
# soup = BeautifulSoup(html_content, 'html.parser')

# Извлечение всех тегов <a>


# Вывод ссылок и их атрибутов href




#_____________________________
import requests
from bs4 import BeautifulSoup

# Загрузка HTML с помощью requests
url = "http://example.com"
response = requests.get(url)
html_content = response.text

# Анализ HTML с помощью BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Извлечение всех тегов <a>
links = soup.find_all('a')

# Вывод ссылок и их атрибутов href
for link in links:
    # Получение атрибута href: None означает, что атрибута нет вовсе,
    # а пустая строка — что атрибут есть, но пустой (href="")
    href = link.get('href')
    if href is not None:
        print(f"Link: {link.text}, Href: {href!r}")
    else:
        print(f"Link: {link.text}, Href: атрибут отсутствует")
