# import requests
#
# # URL целевой страницы и список прокси-серверов
# url = "http://example.com"
# proxy_list = [
#     "http://proxy1.example.com:8080",
#     "http://proxy2.example.com:8080",
#     "http://proxy3.example.com:8080",
# ]

# Проходим по каждому прокси из списка



# Если ни один прокси не сработал, выводим сообщение о неудаче



#_____________________________
import requests

# URL целевой страницы и список прокси-серверов
url = "http://example.com"
proxy_list = [
    "http://proxy1.example.com:8080",
    "http://proxy2.example.com:8080",
    "http://proxy3.example.com:8080",
]

# Проходим по каждому прокси из списка
for proxy in proxy_list:
    try:
        # Настраиваем текущий прокси для HTTP и HTTPS запросов
        proxies = {
            'http': proxy,
            'https': proxy,
        }
        # Отправляем GET-запрос через текущий прокси
        response = requests.get(url, proxies=proxies, timeout=5)

        # Если запрос успешный (код 200), выводим содержимое страницы
        if response.status_code == 200:
            print(response.text)
            break  # Завершаем цикл, если запрос удался

    except requests.RequestException:
        # Сообщаем об ошибке доступа через текущий прокси и переходим к следующему
        print(f"Прокси {proxy} недоступен, пробуем следующий...")

# Если ни один прокси не сработал, выводим сообщение о неудаче
else:
    print("Запрос не удался")
