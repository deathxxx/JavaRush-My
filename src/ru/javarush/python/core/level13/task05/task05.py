# Отправка GET-запроса

# Напишите программу, которая отправляет GET-запрос с параметрами на URL и обрабатывает полученный JSON-ответ.

# Напишите тут ваш код


#_____________________________
import requests

# URL для отправки GET-запроса
url = 'https://api.example.com/data'

# Параметры запроса
params = {
    'param1': 'value1',
    'param2': 'value2'
}

# Отправка GET-запроса
response = requests.get(url, params=params)

# Проверка успешности запроса
if response.status_code == 200:
    # Обработка JSON-ответа
    data = response.json()
    # Вывод данных
    print(data)
else:
    print(f"Запрос не удался с кодом состояния: {response.status_code}")
