# import requests
# import time
# import random
#
# # Определяем URL, к которому будем отправлять запросы
# url = "https://httpbin.org/get"
#
# # Заголовки для имитации пользовательского агента
# headers = {
#     "User-Agent": "MyCustomUserAgent/1.0"
# }
#
# # Создаем сессию для сохранения состояния (например, куки)
# session = requests.Session()
#
# # Цикл для отправки пяти запросов




#_____________________________
import requests
import time
import random

# Определяем URL, к которому будем отправлять запросы
url = "https://httpbin.org/get"

# Заголовки для имитации пользовательского агента
headers = {
    "User-Agent": "MyCustomUserAgent/1.0"
}

# Создаем сессию для сохранения состояния (например, куки)
session = requests.Session()

# Цикл для отправки пяти запросов
for _ in range(5):
    # Отправляем GET-запрос к URL с указанными заголовками
    response = session.get(url, headers=headers)

    # Выводим статус-код ответа
    print(f"Статус-код: {response.status_code}")

    # Пауза на случайное время от 2 до 5 секунд между запросами
    time.sleep(random.uniform(2, 5))
