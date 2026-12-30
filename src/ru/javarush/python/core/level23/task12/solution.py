# import requests
# from bs4 import BeautifulSoup
#
# # URL-адрес для извлечения данных
# url = "http://example.com"
#
# # Выполняем GET-запрос к указанному URL
# response = requests.get(url)
#
# # Парсим HTML-документ с помощью BeautifulSoup
# soup = BeautifulSoup(response.text, 'html.parser')

# Извлекаем и выводим все заголовки (h1, h2, h3)


# Извлекаем и выводим содержимое всех параграфов



#_____________________________
import requests
from bs4 import BeautifulSoup

# URL-адрес для извлечения данных
url = "http://example.com"

# Выполняем GET-запрос к указанному URL
response = requests.get(url)

# Парсим HTML-документ с помощью BeautifulSoup
soup = BeautifulSoup(response.text, 'html.parser')

# Извлекаем и выводим все заголовки (h1, h2, h3)
for heading in soup.find_all(['h1', 'h2', 'h3']):
    # Получаем текст заголовка и выводим его
    print(heading.get_text())

# Извлекаем и выводим содержимое всех параграфов
for paragraph in soup.find_all('p'):
    # Получаем текст параграфа
    paragraph_text = paragraph.get_text()
    # Выводим текст только если он превышает 100 символов
    if len(paragraph_text) > 100:
        print(paragraph_text)
