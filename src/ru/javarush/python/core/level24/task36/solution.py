# # Импортируем библиотеку для выполнения HTTP-запросов и настройки ретраев
# import requests
# from requests.adapters import HTTPAdapter
# from urllib3.util.retry import Retry

# # URL для загрузки данных
# url = "http://example.com"

# # Создаем сессию для выполнения HTTP-запросов
# session = requests.Session()

# # Настраиваем стратегию повторных попыток



# # Устанавливаем адаптер с настройками повторных попыток
# adapter = HTTPAdapter(max_retries=retries)
# session.mount('http://', adapter)
# session.mount('https://', adapter)

# # Пытаемся выполнить запрос с таймаутом в 10 секунд
# try:
#     response = session.get(url, timeout=10)
#     # Проверяем успешность ответа
#     response.raise_for_status()  # Вызовет ошибку, если статус не успешный

#     data = response.content  # Сохраняем содержимое ответа

# # Обработка всех возможных ошибок запроса
# except requests.exceptions.RequestException as e:




#_____________________________
# Импортируем библиотеку для выполнения HTTP-запросов и настройки ретраев
import requests
from requests.adapters import HTTPAdapter
from urllib3.util.retry import Retry

# URL для загрузки данных
url = "http://example.com"

# Создаем сессию для выполнения HTTP-запросов
session = requests.Session()

# Настраиваем стратегию повторных попыток
retries = Retry(
    total=5,  # Общее количество повторных попыток
    backoff_factor=1,  # Задержка между повторными попытками
    status_forcelist=[500, 502, 503, 504]  # Повторять при этих статус-кодах
)

# Устанавливаем адаптер с настройками повторных попыток
adapter = HTTPAdapter(max_retries=retries)
session.mount('http://', adapter)
session.mount('https://', adapter)

# Пытаемся выполнить запрос с таймаутом в 10 секунд
try:
    response = session.get(url, timeout=10)
    # Проверяем успешность ответа
    response.raise_for_status()  # Вызовет ошибку, если статус не успешный
    print("Данные успешно загружены!")
    data = response.content  # Сохраняем содержимое ответа

# Обработка всех возможных ошибок запроса
except requests.exceptions.RequestException as e:
    print(f"Ошибка загрузки данных: {e}")
