# from requests_html import HTMLSession
#
# # Указываем URL динамической страницы и CSS селектор для извлечения:
# # на учебной странице quotes.toscrape.com/js/ цитаты вставляет в страницу JavaScript,
# # в исходном HTML их нет, поэтому без render список будет пустым
# url = 'https://quotes.toscrape.com/js/'
# selector = '.quote .text'  # CSS селектор текста каждой цитаты в списке
#
# # Создаем новую сессию для выполнения HTTP-запросов
# session = HTMLSession()

# Отправляем GET-запрос к указанному URL и проверяем, что страница получена


# Выполняем JavaScript на странице, чтобы загрузить динамические данные


# Извлекаем элементы по указанному CSS селектору


# Проходим по каждому найденному элементу и выводим его текстовое содержимое


# Закрываем сессию и запущенный для рендеринга браузер




#_____________________________
from requests_html import HTMLSession

# Указываем URL динамической страницы и CSS селектор для извлечения:
# на учебной странице quotes.toscrape.com/js/ цитаты вставляет в страницу JavaScript,
# в исходном HTML их нет, поэтому без render список будет пустым
url = 'https://quotes.toscrape.com/js/'
selector = '.quote .text'  # CSS селектор текста каждой цитаты в списке

# Создаем новую сессию для выполнения HTTP-запросов
session = HTMLSession()

# Отправляем GET-запрос к указанному URL и проверяем, что страница получена
response = session.get(url, timeout=10)
response.raise_for_status()

# Выполняем JavaScript на странице, чтобы загрузить динамические данные
response.html.render(timeout=20)

# Извлекаем элементы по указанному CSS селектору
elements = response.html.find(selector)

# Проходим по каждому найденному элементу и выводим его текстовое содержимое
for element in elements:
    print(element.text)

# Закрываем сессию и запущенный для рендеринга браузер
session.close()
