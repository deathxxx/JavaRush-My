# import requests
# from bs4 import BeautifulSoup
#
# # URL-адрес для первой страницы блога и общий список для хранения всех заголовков
# base_url = "http://example.com/blog?page="
# all_titles = []
#
# # Проходим по первым трем страницам блога
# for page in range(1, 4):
#     # Формируем URL для текущей страницы

    # Выполняем GET-запрос к странице

    # Создаем объект BeautifulSoup для парсинга HTML-контента


    # Извлекаем заголовки статей, находящиеся в тегах h2 с классом 'post-title'


    # Добавляем текст каждого заголовка в общий список, убирая лишние пробелы


# Выводим все заголовки статей




#_____________________________
import requests
from bs4 import BeautifulSoup

# URL-адрес для первой страницы блога и общий список для хранения всех заголовков
base_url = "http://example.com/blog?page="
all_titles = []

# Проходим по первым трем страницам блога
for page in range(1, 4):
    # Формируем URL для текущей страницы
    url = base_url + str(page)
    # Выполняем GET-запрос к странице
    response = requests.get(url)
    # Создаем объект BeautifulSoup для парсинга HTML-контента
    soup = BeautifulSoup(response.text, 'html.parser')

    # Извлекаем заголовки статей, находящиеся в тегах h2 с классом 'post-title'
    titles = soup.find_all('h2', class_='post-title')

    # Добавляем текст каждого заголовка в общий список, убирая лишние пробелы
    all_titles.extend([title.get_text(strip=True) for title in titles])

# Выводим все заголовки статей
for title in all_titles:
    print(title)
