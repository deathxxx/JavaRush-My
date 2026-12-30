# Использование прокси-сервера с модулем http.client

# Напишите программу, которая отправляет GET-запрос через прокси-сервер с использованием библиотеки http.client.

# Напишите тут ваш код


#_____________________________
import http.client

# Прокси-сервер (адрес-пример: замените его адресом и портом доступного вам прокси)
proxy_host = "proxy.example.com"
proxy_port = 8080

# Целевой сервер и полный URL запрашиваемого ресурса
target_host = "www.example.com"
target_url = "http://www.example.com/"

# Устанавливаем соединение с прокси-сервером
conn = http.client.HTTPConnection(proxy_host, proxy_port, timeout=10)

# Заголовок прокси-запроса: Host указывает целевой сервер
headers = {"Host": target_host}

try:
    # Отправляем GET-запрос через прокси: в строке запроса стоит полный URL
    # целевого ресурса, по нему прокси понимает, куда переслать запрос
    conn.request("GET", target_url, headers=headers)

    # Получаем и обрабатываем ответ
    response = conn.getresponse()
    print(response.status, response.reason)
    data = response.read()
    print(data.decode('utf-8'))
except OSError as e:
    print("Не удалось выполнить запрос через прокси:", e)
finally:
    # Закрываем соединение
    conn.close()
