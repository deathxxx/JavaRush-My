# import requests
# import requests_cache
# import logging

# # Настройка логирования
# logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# # Настройка кэширования с requests-cache (время жизни кэша 90 секунд)


# # URL для запроса комментариев
# url = "https://jsonplaceholder.typicode.com/comments"

# # Выполняем запрос к API с проверкой кэша
# try:
#     response = requests.get(url)

#     # Проверяем, были ли данные получены из кэша



#     # Проверяем наличие HTTP ошибок
#     response.raise_for_status()
#     comments = response.json()  # Сохраняем данные в переменную

# except requests.exceptions.RequestException as e:
#     logging.error(f"Ошибка при извлечении данных: {e}")
#     comments = None

# # Выводим количество полученных комментариев, если они успешно извлечены
# if comments:
#     print(f"Количество полученных комментариев: {len(comments)}")
# else:
#     print("Не удалось получить комментарии.")



#_____________________________
# Импортируем библиотеки для выполнения HTTP-запросов, кэширования и логирования
import requests
import requests_cache
import logging

# Настройка логирования
logging.basicConfig(level=logging.INFO, format='%(asctime)s - %(levelname)s - %(message)s')

# Настройка кэширования с requests-cache (время жизни кэша 90 секунд)
requests_cache.install_cache('comments_cache', expire_after=90)

# URL для запроса комментариев
url = "https://jsonplaceholder.typicode.com/comments"

# Выполняем запрос к API с проверкой кэша
try:
    response = requests.get(url)

    # Проверяем, были ли данные получены из кэша
    if response.from_cache:
        logging.info("Данные извлечены из кэша")
    else:
        logging.info("Данные получены с сервера")

    # Проверяем наличие HTTP ошибок
    response.raise_for_status()
    comments = response.json()  # Сохраняем данные в переменную

except requests.exceptions.RequestException as e:
    logging.error(f"Ошибка при извлечении данных: {e}")
    comments = None

# Выводим количество полученных комментариев, если они успешно извлечены
if comments:
    print(f"Количество полученных комментариев: {len(comments)}")
else:
    print("Не удалось получить комментарии.")
