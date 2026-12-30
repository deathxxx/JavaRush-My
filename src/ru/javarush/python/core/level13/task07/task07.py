# Обработка ответов сервера с модулем requests

# Напишите программу, которая отправляет GET-запрос на сервер и обрабатывает ответ, включая статус-код, заголовки и тело ответа.

# Напишите тут ваш код


#_____________________________
import requests

# URL для отправки GET-запроса
url = 'https://jsonplaceholder.typicode.com/posts/1'

# Отправка GET-запроса
response = requests.get(url)

# Обработка ответа
status_code = response.status_code
headers = response.headers
body = response.text

# Вывод результатов
print(f'Status Code: {status_code}')
print('Headers:')
for key, value in headers.items():
    print(f'  {key}: {value}')
print('Body:')
print(body)
