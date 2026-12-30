# import urllib3
# from urllib3.util import Retry
# from urllib3.exceptions import HTTPError
#
# # URL для запроса данных
# url = "https://example.com"
#
# # Создаем объект PoolManager для управления запросами
# http = urllib3.PoolManager()
#
# # Настраиваем параметры повторных попыток
#
#
#
# # Оборачиваем PoolManager в конфигурацию повторных попыток
# http = urllib3.PoolManager(retries=retries)
#
# # Пытаемся выполнить GET-запрос к указанному URL
# try:
#     response = http.request('GET', url)
#     # Выводим статус ответа и данные
#     print("Данные успешно получены!")
#     print("Код статуса:", response.status)
#     print("Данные ответа:", response.data.decode('utf-8'))
#
# # Обрабатываем возможные ошибки HTTP
# except HTTPError as e:
#     print("Произошла HTTP ошибка:", e)
#
# # Обрабатываем общие ошибки
# except Exception as e:
#     print("Произошла ошибка:", e)



#_____________________________
import urllib3
from urllib3.util import Retry
from urllib3.exceptions import HTTPError

# URL для запроса данных
url = "https://example.com"

# Создаем объект PoolManager для управления запросами
http = urllib3.PoolManager()

# Настраиваем параметры повторных попыток
retries = Retry(
    total=2,  # Первая попытка + 2 повторные = не более 3 попыток загрузки
    backoff_factor=1,  # Задержка между попытками
    status_forcelist=[500, 502, 503, 504]  # Повторять при этих статус-кодах
)

# Оборачиваем PoolManager в конфигурацию повторных попыток
http = urllib3.PoolManager(retries=retries)

# Пытаемся выполнить GET-запрос к указанному URL
try:
    response = http.request('GET', url)
    # Выводим статус ответа и данные
    print("Данные успешно получены!")
    print("Код статуса:", response.status)
    print("Данные ответа:", response.data.decode('utf-8'))

# Обрабатываем возможные ошибки HTTP
except HTTPError as e:
    print("Произошла HTTP ошибка:", e)

# Обрабатываем общие ошибки
except Exception as e:
    print("Произошла ошибка:", e)
