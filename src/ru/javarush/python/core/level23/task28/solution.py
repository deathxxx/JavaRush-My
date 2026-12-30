# # Импортируем библиотеку BeautifulSoup для парсинга HTML
# from bs4 import BeautifulSoup
#
# # Путь к HTML-файлу, который будем анализировать
# file_path = "example.html"  # Укажите путь к вашему HTML-файлу
#
# # Открываем HTML-файл и читаем его содержимое
# with open(file_path, 'r', encoding='utf-8') as file:
#     html_content = file.read()
#
# # Создаем объект BeautifulSoup для парсинга HTML-контента
#
#
# # Находим все заголовки <h2> с классом 'article-title'
#
#
# # Проходим по каждому найденному заголовку
# for title in titles:
    # Извлекаем текст заголовка, убирая лишние пробелы

    # Пытаемся найти тег <a> внутри заголовка, чтобы получить ссылку

    # Если тег <a> существует и содержит атрибут href, извлекаем URL


    # Выводим информацию в заданном формате




#_____________________________
# Импортируем библиотеку BeautifulSoup для парсинга HTML
from bs4 import BeautifulSoup

# Путь к HTML-файлу, который будем анализировать
file_path = "example.html"  # Укажите путь к вашему HTML-файлу

# Открываем HTML-файл и читаем его содержимое
with open(file_path, 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML-контента
soup = BeautifulSoup(html_content, 'html.parser')

# Находим все заголовки <h2> с классом 'article-title'
titles = soup.find_all('h2', class_='article-title')

# Проходим по каждому найденному заголовку
for title in titles:
    # Извлекаем текст заголовка, убирая лишние пробелы
    title_text = title.get_text(strip=True)
    # Пытаемся найти тег <a> внутри заголовка, чтобы получить ссылку
    link_tag = title.find('a')
    # Если тег <a> существует и содержит атрибут href, извлекаем URL
    link_url = link_tag['href'] if link_tag and 'href' in link_tag.attrs else None

    # Выводим информацию в заданном формате
    if title_text and link_url:
        print(f"Title: {title_text}, Link: {link_url}")
    elif title_text:
        print(f"Title: {title_text}, Link: [нет ссылки]")
    else:
        print("Title: [нет заголовка], Link: [нет ссылки]")
