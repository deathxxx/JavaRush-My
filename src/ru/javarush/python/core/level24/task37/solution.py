# # Импортируем библиотеки для кэширования и выполнения HTTP-запросов
# import requests_cache
# import requests

# # Устанавливаем кэш с временем жизни 60 секунд
# requests_cache.install_cache('user_cache', expire_after=60)

# # Выполняем GET-запрос к API
# response = requests.get('https://jsonplaceholder.typicode.com/users')

# # Определяем, откуда были загружены данные — из кэша или с сервера



# # Извлекаем и выводим имена пользователей
# users = response.json()
# for user in users:
#     print(user['name'])



#_____________________________
# Импортируем библиотеки для кэширования и выполнения HTTP-запросов
import requests_cache
import requests

# Устанавливаем кэш с временем жизни 60 секунд
requests_cache.install_cache('user_cache', expire_after=60)

# Выполняем GET-запрос к API
response = requests.get('https://jsonplaceholder.typicode.com/users')

# Определяем, откуда были загружены данные — из кэша или с сервера
if response.from_cache:
    print("Данные были получены из кэша.")
else:
    print("Данные были получены с сервера.")

# Извлекаем и выводим имена пользователей
users = response.json()
for user in users:
    print(user['name'])
