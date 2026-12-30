# import random
# import requests
#
# # Список HTTP-прокси-серверов в формате http://адрес:порт.
# # Здесь стоят адреса-примеры из диапазонов, отведённых для документации (RFC 5737):
# # замените их адресами HTTP-прокси, которые вам доступны.
# proxy_list = [
#     'http://203.0.113.10:8080',
#     'http://198.51.100.20:3128',
#     'http://192.0.2.30:8000'
# ]
#
# # Случайный выбор прокси-сервера из списка
# selected_proxy = random.choice(proxy_list)
#
# # Настройка прокси для библиотеки requests
# proxies = {
#     'http': selected_proxy,
#     'https': selected_proxy
# }

# Отправка GET-запроса через выбранный прокси-сервер


# Вывод содержимого страницы в консоль




#_____________________________
import random
import requests

# Список HTTP-прокси-серверов в формате http://адрес:порт.
# Здесь стоят адреса-примеры из диапазонов, отведённых для документации (RFC 5737):
# замените их адресами HTTP-прокси, которые вам доступны.
proxy_list = [
    'http://203.0.113.10:8080',
    'http://198.51.100.20:3128',
    'http://192.0.2.30:8000'
]

# Случайный выбор прокси-сервера из списка
selected_proxy = random.choice(proxy_list)

# Настройка прокси для библиотеки requests
proxies = {
    'http': selected_proxy,
    'https': selected_proxy
}

# Отправка GET-запроса через выбранный прокси-сервер.
# Таймаут не даёт программе зависнуть, если прокси не отвечает.
try:
    response = requests.get('http://example.com', proxies=proxies, timeout=10)
    # Ответ с кодом ошибки (например, 407 — прокси требует авторизацию) — не страница сайта
    response.raise_for_status()
except requests.exceptions.RequestException as error:
    print(f"Не удалось получить страницу через прокси {selected_proxy}: {error}")
else:
    # Вывод содержимого страницы в консоль — только после успешного запроса
    print(response.text)
