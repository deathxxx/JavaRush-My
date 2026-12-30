# # Импортируем библиотеку для выполнения HTTP-запросов
# import requests
#
# # URL для запроса шутки о программистах
# url = "https://v2.jokeapi.dev/joke/Programming?type=single"
#
# # Выполняем GET-запрос к API
#
#
# # Проверяем, успешен ли запрос
# if response.status_code == 200:
#     # Извлекаем данные в формате JSON
#
#     # Извлекаем текст шутки и выводим его на экран
#
# else:
#     # Сообщение об ошибке, если запрос не удался




#_____________________________
# Импортируем библиотеку для выполнения HTTP-запросов
import requests

# URL для запроса шутки о программистах
url = "https://v2.jokeapi.dev/joke/Programming?type=single"

# Выполняем GET-запрос к API
response = requests.get(url)

# Проверяем, успешен ли запрос
if response.status_code == 200:
    # Извлекаем данные в формате JSON
    json_data = response.json()
    # Извлекаем текст шутки и выводим его на экран
    joke = json_data.get("joke")
    print(joke)
else:
    # Сообщение об ошибке, если запрос не удался
    print("Не удалось получить шутку. Попробуйте еще раз.")
