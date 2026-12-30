# # Импортируем библиотеку BeautifulSoup для парсинга HTML-контента
# from bs4 import BeautifulSoup
#
# # Загрузка HTML-файла
# with open('example.html', 'r', encoding='utf-8') as file:
#     html_content = file.read()

# Парсим HTML-контент с помощью BeautifulSoup


# Находим все элементы с классом 'article'


# Создаём пустой список для сохранения результатов


# Проходим по каждому найденному элементу статьи


# Выводим каждую статью с её заголовком и ссылкой




#_____________________________
# Импортируем библиотеку BeautifulSoup для парсинга HTML-контента
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Парсим HTML-контент с помощью BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Находим все элементы с классом 'article'
articles = soup.find_all('div', class_='article')

# Создаём пустой список для сохранения результатов
results = []

# Проходим по каждому найденному элементу статьи
for article in articles:
    # Извлекаем заголовок статьи
    headline = article.find('h3', class_='headline').text
    # Извлекаем ссылку на статью
    link = article.find('a', class_='read-more')['href']
    # Добавляем отформатированную строку с заголовком и ссылкой в список результатов
    results.append(f"Статья: {headline}, Ссылка: {link}")

# Выводим каждую статью с её заголовком и ссылкой
for article_info in results:
    print(article_info)
