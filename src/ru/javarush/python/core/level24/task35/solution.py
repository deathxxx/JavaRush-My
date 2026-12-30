# # Импортируем библиотеку для выполнения HTTP-запросов и обработки исключений
# import requests
# from requests.exceptions import Timeout, RequestException

# # URL веб-сайта и продолжительность таймаута
# url = "https://example.com"
# timeout_duration = 5  # Таймаут в секундах

# # Пытаемся выполнить GET-запрос к указанному URL с таймаутом
# try:
#     response = requests.get(url, timeout=timeout_duration)
#     # Если запрос успешен, выводим статус ответа
#     print("Сайт успешно загружен, статус-код:", response.status_code)

# # Обработка ошибки таймаута


# # Обработка других возможных ошибок запроса




#_____________________________
# Импортируем библиотеку для выполнения HTTP-запросов и обработки исключений
import requests
from requests.exceptions import Timeout, RequestException

# URL веб-сайта и продолжительность таймаута
url = "https://example.com"
timeout_duration = 5  # Таймаут в секундах

# Пытаемся выполнить GET-запрос к указанному URL с таймаутом
try:
    response = requests.get(url, timeout=timeout_duration)
    # Если запрос успешен, выводим статус ответа
    print("Сайт успешно загружен, статус-код:", response.status_code)

# Обработка ошибки таймаута
except Timeout:
    print("Превышено время ожидания запроса. Попробуйте позже.")

# Обработка других возможных ошибок запроса
except RequestException as e:
    print(f"Произошла ошибка: {e}")
