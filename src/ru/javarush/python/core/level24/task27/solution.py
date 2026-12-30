# import requests
# from bs4 import BeautifulSoup
# from urllib.parse import urljoin
# 
# # Начальный URL страницы с постами
# current_url = 'http://example.com/start'  # Замените на фактический начальный URL
# all_titles = []  # Список для хранения всех заголовков
# 
# # Цикл для перебора страниц с постами
# while current_url:
    # Выполняем GET-запрос к текущей странице

    # Создаем объект BeautifulSoup для парсинга HTML-контента


    # Извлекаем заголовки постов, предполагая, что они находятся в тегах <h2> с классом 'post-title'

        # Добавляем текст заголовка в список, удаляя лишние пробелы


    # Ищем ссылку на следующую страницу с текстом "Далее"

    # Обновляем URL для следующей итерации или завершаем цикл, если ссылки "Далее" нет


# Выводим все собранные заголовки




#_____________________________
import requests
from bs4 import BeautifulSoup
from urllib.parse import urljoin

# Начальный URL страницы с постами
current_url = 'http://example.com/start'  # Замените на фактический начальный URL
all_titles = []  # Список для хранения всех заголовков

# Цикл для перебора страниц с постами
while current_url:
    # Выполняем GET-запрос к текущей странице
    response = requests.get(current_url, timeout=10)
    response.raise_for_status()
    # Создаем объект BeautifulSoup для парсинга HTML-контента
    soup = BeautifulSoup(response.content, 'html.parser')

    # Извлекаем заголовки постов, предполагая, что они находятся в тегах <h2> с классом 'post-title'
    post_titles = soup.find_all('h2', class_='post-title')
    for title in post_titles:
        # Добавляем текст заголовка в список, удаляя лишние пробелы
        all_titles.append(title.get_text(strip=True))

    # Ищем ссылку на следующую страницу с текстом "Далее"
    next_link = soup.find('a', string='Далее')
    # Обновляем URL для следующей итерации или завершаем цикл, если ссылки "Далее" нет.
    # Адрес с уникальным идентификатором берём из href как есть, а относительную ссылку
    # превращаем в абсолютную относительно текущей страницы.
    if next_link and next_link.get('href'):
        current_url = urljoin(current_url, next_link['href'])
    else:
        current_url = None

# Выводим все собранные заголовки
for title in all_titles:
    print(title)
