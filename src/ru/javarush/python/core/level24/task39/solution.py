# # Импортируем библиотеки для работы с Redis и выполнения HTTP-запросов
# import redis
# import requests

# # Настраиваем подключение к Redis
# cache = redis.StrictRedis(host='localhost', port=6379, db=0, decode_responses=True)
# # Ключ для хранения данных в кэше и время жизни кэша в секундах
# cache_key = 'todos_cache'
# cache_expiration = 120  # 120 секунд

# # Проверяем, есть ли данные в кэше Redis

# if cached_data:
#     print("Данные получены из кэша.")
#     todos_data = cached_data
# else:
#     # Выполняем запрос к API, если данных в кэше нет
#     print("Данные получены с сервера.")
#     response = requests.get("https://jsonplaceholder.typicode.com/todos")

#     if response.status_code == 200:
#         # Сохраняем данные в кэше с заданным временем жизни

#         todos_data = response.text
#     else:
#         raise Exception("Не удалось получить данные с сервера.")

# # Выводим данные
# print(todos_data)



#_____________________________
# Импортируем библиотеки для работы с Redis и выполнения HTTP-запросов
import redis
import requests

# Настраиваем подключение к Redis
cache = redis.StrictRedis(host='localhost', port=6379, db=0, decode_responses=True)
# Ключ для хранения данных в кэше и время жизни кэша в секундах
cache_key = 'todos_cache'
cache_expiration = 120  # 120 секунд

# Проверяем, есть ли данные в кэше Redis
cached_data = cache.get(cache_key)
if cached_data:
    print("Данные получены из кэша.")
    todos_data = cached_data
else:
    # Выполняем запрос к API, если данных в кэше нет
    print("Данные получены с сервера.")
    response = requests.get("https://jsonplaceholder.typicode.com/todos")

    if response.status_code == 200:
        # Сохраняем данные в кэше с заданным временем жизни
        cache.setex(cache_key, cache_expiration, response.text)
        todos_data = response.text
    else:
        raise Exception("Не удалось получить данные с сервера.")

# Выводим данные
print(todos_data)
