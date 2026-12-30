# import requests
# from bs4 import BeautifulSoup
#
# # Загрузить HTML-страницу
# url = "http://example.com"  # Замените на URL вашей страницы
# response = requests.get(url)

# Парсить HTML с помощью BeautifulSoup


# Найти первую ссылку с классом "external-link"


# Проверить, что ссылка найдена, и вывести её URL



#_____________________________
import requests
from bs4 import BeautifulSoup

# Загрузить HTML-страницу
url = "http://example.com"  # Замените на URL вашей страницы
response = requests.get(url)

# Парсить HTML с помощью BeautifulSoup
soup = BeautifulSoup(response.text, 'html.parser')

# Найти первую ссылку с классом "external-link"
link = soup.select_one('a.external-link')

# Проверить, что ссылка найдена, и вывести её URL
if link and 'href' in link.attrs:
    print(link['href'])
else:
    print("Ссылка с классом 'external-link' не найдена.")
