# import requests
#
# # Укажите адрес и порт вашего прокси-сервера в этой переменной
# proxy = "http://your-proxy-address:port"
#
# # Настройки прокси
# proxies = {
#     "http": proxy,
#     "https": proxy
# }

# Выполнение GET-запроса к сайту "http://example.com" с использованием прокси


# Проверка успешности запроса


# Вывод содержимого страницы



#_____________________________
import requests

# Укажите адрес и порт вашего прокси-сервера в этой переменной
proxy = "http://your-proxy-address:port"

# Настройки прокси
proxies = {
    "http": proxy,
    "https": proxy
}

# Выполнение GET-запроса к сайту "http://example.com" с использованием прокси
response = requests.get("http://example.com", proxies=proxies)

# Проверка успешности запроса
response.raise_for_status()

# Вывод содержимого страницы
print(response.text)
