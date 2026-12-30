# import requests
# import time
# from itertools import cycle
#
# # Функция для загрузки списка прокси из файла (пустые строки пропускаются)
# def load_proxies(filename):
#     with open(filename, 'r') as file:
#         return [line.strip() for line in file if line.strip()]
#
# # Функция для записи в лог времени запроса, прокси и результата
# def log_request(proxy, log_filename, result):
#
#
# # Функция для отправки тестового запроса для проверки доступности прокси
# def send_test_request(proxy_url, log_filename):
#
#
# # Функция для фильтрации доступных прокси
# def filter_available_proxies(proxies, log_filename):
#
#
# # Функция для выполнения запроса через определенный прокси и логирования его результата
# def make_request_with_proxy(url, proxy, log_filename):
#
#
# # Основная функция для управления прокси-пулом и отправки запросов
# def send_requests_with_proxy_pool(proxies, url, log_filename, request_limit=5):
#
#
# # Главная функция программы
# def main():
#     filename = 'proxies.txt'
#     log_filename = 'requests_log.txt'
#     url = "http://example.com"
#
#     # Шаг 1: Загрузить прокси из файла
#     proxies = load_proxies(filename)
#
#     # Шаг 2: Фильтрация доступных прокси
#     available_proxies = filter_available_proxies(proxies, log_filename)
#
#     # Шаг 3: Отправка запросов через прокси-пул
#     send_requests_with_proxy_pool(available_proxies, url, log_filename)
#
# # Запускаем основную функцию
# main()
#


#_____________________________
import requests
import time
from itertools import cycle

# Функция для загрузки списка прокси из файла (пустые строки пропускаются)
def load_proxies(filename):
    with open(filename, 'r') as file:
        return [line.strip() for line in file if line.strip()]

# Функция для записи в лог времени запроса, прокси и результата
def log_request(proxy, log_filename, result):
    with open(log_filename, 'a') as log_file:
        log_file.write(f"{time.strftime('%Y-%m-%d %H:%M:%S')} - {proxy} - {result}\n")

# Функция для отправки тестового запроса для проверки доступности прокси
def send_test_request(proxy_url, log_filename):
    try:
        response = requests.get('http://example.com', proxies={"http": proxy_url, "https": proxy_url}, timeout=5)
        log_request(proxy_url, log_filename, f"проверка доступности: статус {response.status_code}")
        return response.status_code == 200
    except requests.RequestException as error:
        log_request(proxy_url, log_filename, f"проверка доступности: ошибка {type(error).__name__}")
        return False

# Функция для фильтрации доступных прокси
def filter_available_proxies(proxies, log_filename):
    return [proxy for proxy in proxies if send_test_request(proxy, log_filename)]

# Функция для выполнения запроса через определенный прокси и логирования его результата
def make_request_with_proxy(url, proxy, log_filename):
    try:
        response = requests.get(url, proxies={"http": proxy, "https": proxy}, timeout=5)
    except requests.RequestException as error:
        # Запрос не удался — это тоже записываем в лог
        log_request(proxy, log_filename, f"ошибка {type(error).__name__}")
        print(f"Не удалось получить страницу с использованием прокси {proxy}. Переходим к следующему прокси.")
        return False
    log_request(proxy, log_filename, f"статус {response.status_code}")
    if response.status_code == 200:
        print(f"Страница успешно получена с использованием прокси {proxy}")
        return True
    print(f"Прокси {proxy} вернул статус {response.status_code}. Переходим к следующему прокси.")
    return False

# Основная функция для управления прокси-пулом и отправки запросов
def send_requests_with_proxy_pool(proxies, url, log_filename, request_limit=5):
    if not proxies:
        print("Нет доступных прокси-серверов")
        return
    proxy_pool = cycle(proxies)
    for _ in range(request_limit):
        # Каждый следующий запрос — через следующий прокси из пула
        proxy = next(proxy_pool)
        make_request_with_proxy(url, proxy, log_filename)

# Главная функция программы
def main():
    filename = 'proxies.txt'
    log_filename = 'requests_log.txt'
    url = "http://example.com"

    # Шаг 1: Загрузить прокси из файла
    proxies = load_proxies(filename)

    # Шаг 2: Фильтрация доступных прокси
    available_proxies = filter_available_proxies(proxies, log_filename)

    # Шаг 3: Отправка запросов через прокси-пул
    send_requests_with_proxy_pool(available_proxies, url, log_filename)

# Запускаем основную функцию
main()
