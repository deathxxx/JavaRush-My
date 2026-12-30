# import requests
#
# # Указываем URL страницы, которую необходимо загрузить
# url = "https://example.com"

# Пытаемся выполнить GET-запрос к указанному URL

    # Проверяем, успешен ли запрос (код 200)

        # Если код ответа не 200, выводим сообщение с кодом ошибки


# Обрабатываем возможные ошибки соединения




#_____________________________
import requests

# Указываем URL страницы, которую необходимо загрузить
url = "https://example.com"

# Пытаемся выполнить GET-запрос к указанному URL
try:
    response = requests.get(url)
    # Проверяем, успешен ли запрос (код 200)
    if response.status_code == 200:
        html_content = response.text
        print("Страница успешно загружена.")
    else:
        # Если код ответа не 200, выводим сообщение с кодом ошибки
        print(f"Не удалось загрузить страницу. Код ответа: {response.status_code}")
        html_content = None

# Обрабатываем возможные ошибки соединения
except requests.exceptions.RequestException as e:
    print(f"Ошибка соединения: {e}")
    html_content = None
