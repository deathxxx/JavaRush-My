# # Импортируем необходимые библиотеки для выполнения HTTP-запросов и парсинга HTML
# import requests
# from bs4 import BeautifulSoup
# from urllib.parse import urljoin
# 
# # URL-адрес страницы с продуктами и номер страницы для начала
# base_url = "http://example.com/products"
# page_number = 1
# # Адрес первой страницы в заданном формате: http://example.com/products?page=1
# 
# 
# # Начинаем перебор страниц
# while True:
    # Выполняем GET-запрос к текущей странице


    # Создаем объект BeautifulSoup для парсинга HTML-контента


    # Извлекаем данные о продуктах с класса 'product'


        # Извлекаем название и цену продукта


    # Проверяем, есть ли ссылка "Далее" для перехода на следующую страницу


         # Если ссылки "Далее" нет, завершаем перебор страниц

    # Переходим к следующей странице по адресу из ссылки "Далее"
    # (?page=2, ?page=3, ...); относительный href дополняем до полного URL




#_____________________________
# Импортируем необходимые библиотеки для выполнения HTTP-запросов и парсинга HTML
import requests
from bs4 import BeautifulSoup
from urllib.parse import urljoin

# URL-адрес страницы с продуктами и номер страницы для начала
base_url = "http://example.com/products"
page_number = 1
# Адрес первой страницы в заданном формате: http://example.com/products?page=1
url = f"{base_url}?page={page_number}"

# Начинаем перебор страниц
while True:
    # Выполняем GET-запрос к текущей странице
    response = requests.get(url, timeout=10)
    response.raise_for_status()
    # Создаем объект BeautifulSoup для парсинга HTML-контента
    soup = BeautifulSoup(response.text, 'html.parser')

    # Извлекаем данные о продуктах с класса 'product'
    products = soup.find_all(class_='product')
    for product in products:
        # Извлекаем название и цену продукта
        name = product.find(class_='name').text.strip()  # Предполагается, что класс 'name' содержит название
        price = product.find(class_='price').text.strip()  # Предполагается, что класс 'price' содержит цену
        print(f"Название: {name}, Цена: {price}")

    # Проверяем, есть ли ссылка "Далее" для перехода на следующую страницу
    next_link = soup.find('a', string='Далее')
    if not next_link or not next_link.get('href'):
        break  # Если ссылки "Далее" нет, завершаем перебор страниц

    # Переходим к следующей странице по адресу из ссылки "Далее"
    # (?page=2, ?page=3, ...); относительный href дополняем до полного URL
    url = urljoin(url, next_link['href'])
