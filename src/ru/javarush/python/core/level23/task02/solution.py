import requests

# Запрос пользователя на ввод userId


# URL для обращения к API


# Параметры запроса


# Отправка GET-запроса


# Обработка ответа в формате JSON


# Извлечение и вывод заголовков (title) всех постов



#_____________________________
import requests

# Запрос пользователя на ввод userId
user_id = input("Введите userId: ")

# URL для обращения к API
url = "https://jsonplaceholder.typicode.com/posts"

# Параметры запроса
params = {'userId': user_id}

# Отправка GET-запроса
response = requests.get(url, params=params)

# Обработка ответа в формате JSON
posts = response.json()

# Извлечение и вывод заголовков (title) всех постов
for post in posts:
    print(post['title'])
