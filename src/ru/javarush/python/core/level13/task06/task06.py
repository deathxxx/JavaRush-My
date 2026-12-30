# Отправка POST-запроса

# Напишите программу, которая отправляет POST-запрос с JSON-данными на URL и обрабатывает полученный JSON-ответ.

# Напишите тут ваш код


#_____________________________
import requests
import json

# URL для отправки POST-запроса
url = 'http://example.com/api'

# Данные, которые будут отправлены в виде JSON
data = {
    'name': 'John',
    'age': 30,
    'city': 'New York'
}

# Отправка POST-запроса с JSON-данными
response = requests.post(url, json=data)

# Проверка успешности запроса
if response.status_code == 200:
    # Обработка полученного JSON-ответа
    response_data = response.json()
    print(json.dumps(response_data, indent=4))  # Печать ответных данных в красивом формате
else:
    print(f"POST запрос не удался, статус код: {response.status_code}")
