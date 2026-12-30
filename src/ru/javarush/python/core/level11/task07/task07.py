# Использование пакета requests.

# Используйте пакет requests для выполнения GET-запроса к API.
# Выполните следующие шаги:
# Установите пакет requests с помощью pip.
# Используйте пакет requests для выполнения GET-запроса к API, например, к https://jsonplaceholder.typicode.com.
# Выведите на экран результат запроса.

# Напишите тут ваш код


#_____________________________
import requests

# Выполнение GET-запроса к API
response = requests.get('https://jsonplaceholder.typicode.com/posts')

# Вывод результата запроса
print(response.json())
