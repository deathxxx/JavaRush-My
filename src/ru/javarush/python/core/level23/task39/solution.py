# Импортируем необходимые библиотеки для выполнения HTTP-запросов, парсинга HTML и работы с CSV
import requests
from bs4 import BeautifulSoup
import csv
import time

# URL страницы, с которой будем извлекать заголовок


# Определяем максимальное количество попыток


# Пытаемся выполнить запрос к URL несколько раз при ошибках


# Если заголовок извлечен успешно, сохраняем его в CSV файл




#_____________________________
# Импортируем необходимые библиотеки для выполнения HTTP-запросов, парсинга HTML и работы с CSV
import requests
from bs4 import BeautifulSoup
import csv
import time

# URL страницы, с которой будем извлекать заголовок
url = 'https://example.com'

# Определяем максимальное количество попыток
retries = 3
attempts = 0  # Счетчик попыток

# Пытаемся выполнить запрос к URL несколько раз при ошибках
while attempts < retries:
    try:
        # Выполняем GET-запрос с тайм-аутом в 5 секунд
        response = requests.get(url, timeout=5)
        # Проверяем успешность запроса; если запрос не успешен, возникнет исключение
        response.raise_for_status()

        # Создаем объект BeautifulSoup для парсинга HTML-контента
        soup = BeautifulSoup(response.content, 'html.parser')

        # Извлекаем заголовок страницы, если он существует, или выводим 'No Title Found'
        title = soup.title.string.strip() if soup.title else 'No Title Found'

        # Прерываем цикл, если заголовок успешно извлечен
        break
    except (requests.exceptions.RequestException, requests.exceptions.Timeout) as e:
        # Если запрос не удался, выводим сообщение об ошибке и увеличиваем счетчик попыток
        print(f"Попытка {attempts + 1} не удалась: {e}")
        attempts += 1
        # Пауза перед повторной попыткой
        time.sleep(1)

# Если заголовок извлечен успешно, сохраняем его в CSV файл
if title:
    with open('titles.csv', 'a', newline='', encoding='utf-8') as csvfile:
        writer = csv.writer(csvfile)
        # Записываем заголовок в новый ряд CSV файла
        writer.writerow([title])
    print(f"Заголовок '{title}' сохранен в 'titles.csv'.")
else:
    print("Не удалось извлечь заголовок после нескольких попыток.")
