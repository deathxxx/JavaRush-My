# import requests
# from bs4 import BeautifulSoup
#
# # Загрузка HTML-страницы
# url = "http://example.com"
# response = requests.get(url)

# Создание объекта BeautifulSoup для парсинга HTML


# Извлечение текста заголовка страницы


# Вывод текста заголовка



#_____________________________
import requests
from bs4 import BeautifulSoup

# Загрузка HTML-страницы
url = "http://example.com"
response = requests.get(url)

# Создание объекта BeautifulSoup для парсинга HTML
soup = BeautifulSoup(response.text, 'html.parser')

# Извлечение текста заголовка страницы
title_text = soup.title.string

# Вывод текста заголовка
print(title_text)
