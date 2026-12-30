# import sys
# import requests
# import time
#
# # API-ключ сервиса 2Captcha и URL изображения CAPTCHA пользователь вводит при запуске программы
# API_KEY = input("Введите API-ключ 2Captcha: ").strip()
# CAPTCHA_URL = input("Введите URL изображения CAPTCHA: ").strip()
#
# # Загружаем изображение CAPTCHA; ответ с кодом ошибки (например, 404) — не изображение
# image_response = requests.get(CAPTCHA_URL, timeout=10)
# image_response.raise_for_status()
# captcha_image = image_response.content

# Отправляем изображение на решение в сервис 2Captcha


# Если сервис не принял CAPTCHA (неверный ключ, нулевой баланс и т. п.), в поле request лежит код ошибки


# Получаем идентификатор запроса для решения CAPTCHA



# Начинаем цикл проверки статуса решения CAPTCHA
# while True:
    # Отправляем запрос на проверку статуса решения


    # Если CAPTCHA решена, выводим решение

    # Если решение еще не готово, ждем 5 секунд и повторяем запрос

    # Если произошла ошибка, выводим сообщение и прекращаем выполнение




#_____________________________
import sys
import requests
import base64
import time

# API-ключ сервиса 2Captcha и URL изображения CAPTCHA пользователь вводит при запуске программы
API_KEY = input("Введите API-ключ 2Captcha: ").strip()
CAPTCHA_URL = input("Введите URL изображения CAPTCHA: ").strip()

# Загружаем изображение CAPTCHA; ответ с кодом ошибки (например, 404) — не изображение
image_response = requests.get(CAPTCHA_URL, timeout=10)
image_response.raise_for_status()
captcha_image = image_response.content

# Кодируем изображение CAPTCHA в base64
captcha_base64 = base64.b64encode(captcha_image).decode('utf-8')

# Отправляем изображение на решение в сервис 2Captcha
response = requests.post(
    'https://2captcha.com/in.php',
    data={
        'key': API_KEY,
        'method': 'base64',
        'body': captcha_base64,  # Передаем закодированное изображение CAPTCHA в base64
        'json': 1  # Запрашиваем ответ в формате JSON
    },
    timeout=30
)
submit_result = response.json()

# Если сервис не принял CAPTCHA (неверный ключ, нулевой баланс и т. п.), в поле request лежит код ошибки
if submit_result.get('status') != 1:
    sys.exit(f"Ошибка при отправке CAPTCHA: {submit_result.get('request')}")

# Получаем идентификатор запроса для решения CAPTCHA
request_id = submit_result.get('request')

# Начинаем цикл проверки статуса решения CAPTCHA
while True:
    # Отправляем запрос на проверку статуса решения
    result = requests.get(
        'https://2captcha.com/res.php',
        params={'key': API_KEY, 'action': 'get', 'id': request_id, 'json': 1},
        timeout=30
    ).json()

    # Если CAPTCHA решена, выводим решение
    if result.get('status') == 1:
        captcha_solution = result.get('request')
        print("Решение CAPTCHA:", captcha_solution)
        break
    # Если решение еще не готово, ждем 5 секунд и повторяем запрос
    elif result.get('request') == 'CAPCHA_NOT_READY':
        time.sleep(5)
    # Если произошла ошибка, выводим сообщение и прекращаем выполнение
    else:
        sys.exit(f"Ошибка при решении CAPTCHA: {result.get('request')}")
