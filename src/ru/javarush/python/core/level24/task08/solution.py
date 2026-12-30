# from requests_html import HTMLSession
# import csv
#
# # Указываем URL страницы для рендеринга: учебная страница, у которой карточки товаров
# # и ссылки на них появляются только после выполнения JavaScript
# url = 'https://www.scrapingcourse.com/javascript-rendering'
#
# # Создаем сессию для выполнения HTTP-запросов и рендеринга страницы
# session = HTMLSession()

# Пытаемся загрузить и рендерить страницу

    # Загружаем страницу с помощью GET-запроса с тайм-аутом 10 секунд

    # Выполняем рендеринг JavaScript с тайм-аутом 20 секунд


    # Извлекаем заголовки, подзаголовки и ссылки (только теги <a> с атрибутом href)


# Обрабатываем возможные ошибки при рендеринге или запросе



    # Закрываем сессию и запущенный для рендеринга браузер

# Имя файла для сохранения данных
# filename = 'output.csv'

# Открываем файл для записи данных


    # Записываем заголовки колонок в CSV-файл


    # Определяем максимальное количество элементов среди заголовков, подзаголовков и ссылок


    # Записываем данные построчно в CSV-файл




#_____________________________
from requests_html import HTMLSession
import csv

# Указываем URL страницы для рендеринга: учебная страница, у которой карточки товаров
# и ссылки на них появляются только после выполнения JavaScript
url = 'https://www.scrapingcourse.com/javascript-rendering'

# Создаем сессию для выполнения HTTP-запросов и рендеринга страницы
session = HTMLSession()

# Пытаемся загрузить и рендерить страницу
try:
    # Загружаем страницу с помощью GET-запроса с тайм-аутом 10 секунд
    response = session.get(url, timeout=10)
    response.raise_for_status()
    # Выполняем рендеринг JavaScript с тайм-аутом 20 секунд
    response.html.render(timeout=20)

    # Извлекаем заголовки, подзаголовки и ссылки (только теги <a> с атрибутом href)
    headers = response.html.find('h1')
    subheaders = response.html.find('h2')
    links = response.html.find('a[href]')

# Обрабатываем возможные ошибки при рендеринге или запросе
except Exception as e:
    print(f"Произошла ошибка: {e}")
    headers, subheaders, links = [], [], []  # Если произошла ошибка, присваиваем пустые списки
finally:
    # Закрываем сессию и запущенный для рендеринга браузер
    session.close()


# Имя файла для сохранения данных
filename = 'output.csv'

# Открываем файл для записи данных
with open(filename, mode='w', newline='', encoding='utf-8') as file:
    writer = csv.writer(file)

    # Записываем заголовки колонок в CSV-файл
    writer.writerow(['Headers', 'Subheaders', 'Links'])

    # Определяем максимальное количество элементов среди заголовков, подзаголовков и ссылок
    max_len = max(len(headers), len(subheaders), len(links))

    # Записываем данные построчно в CSV-файл
    for i in range(max_len):
        row = [
            headers[i].text if i < len(headers) else '',  # Текст заголовка, если существует
            subheaders[i].text if i < len(subheaders) else '',  # Текст подзаголовка, если существует
            links[i].attrs['href'] if i < len(links) else ''  # Ссылка, если существует
        ]
        writer.writerow(row)
