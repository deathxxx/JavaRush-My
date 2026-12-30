# import requests
#
# # Защищенная страница учебного сайта ScrapingCourse: без входа в аккаунт сервер
# # перенаправляет на страницу входа (демо-учетные данные указаны на странице
# # https://www.scrapingcourse.com/login).
# url = 'https://www.scrapingcourse.com/dashboard'
#
# # Cookies сессии, скопированные из DevTools: после входа на сайт откройте вкладку
# # Application -> Cookies -> https://www.scrapingcourse.com и перенесите сюда значения.
# # scrapingcoursecom_session — cookie сессии, по которой сервер узнает вошедшего пользователя;
# # AWSALB — cookie балансировщика нагрузки: без нее запрос может попасть на другой сервер,
# # который эту сессию не знает. Значения ниже — заготовки: у каждого пользователя они свои
# # и действуют, пока жива сессия (около двух часов).
# cookies = {
#     'scrapingcoursecom_session': 'PASTE_VALUE_FROM_DEVTOOLS',
#     'AWSALB': 'PASTE_VALUE_FROM_DEVTOOLS',
# }
#
# # Передаем cookies в заголовке Cookie HTTP-запроса
# headers = ???
#
# # Отправляем GET-запрос с cookies. Перенаправления не выполняем: иначе при устаревших
# # cookies requests молча перейдет на страницу входа и получит ее с кодом 200
# response = ???
#
# # Проверка успешности запроса: доступ есть, только если сервер отдал саму страницу
# if response.status_code == 200:
#     # Вывод данных на экран
#     print("Данные с защищенной страницы:")
#     print(response.text)
# elif response.is_redirect:
#     print("Доступ не получен: сервер перенаправил на", response.headers.get('Location'))
#     print("Cookies устарели или скопированы неверно — войдите на сайт заново и обновите их.")
# else:
#     print("Не удалось получить доступ к защищенной странице. Код ошибки:", response.status_code)
#
#

#_____________________________
import requests

# Защищенная страница учебного сайта ScrapingCourse: без входа в аккаунт сервер
# перенаправляет на страницу входа (демо-учетные данные указаны на странице
# https://www.scrapingcourse.com/login).
url = 'https://www.scrapingcourse.com/dashboard'

# Cookies сессии, скопированные из DevTools: после входа на сайт откройте вкладку
# Application -> Cookies -> https://www.scrapingcourse.com и перенесите сюда значения.
# scrapingcoursecom_session — cookie сессии, по которой сервер узнает вошедшего пользователя;
# AWSALB — cookie балансировщика нагрузки: без нее запрос может попасть на другой сервер,
# который эту сессию не знает. Значения ниже — заготовки: у каждого пользователя они свои
# и действуют, пока жива сессия (около двух часов).
cookies = {
    'scrapingcoursecom_session': 'PASTE_VALUE_FROM_DEVTOOLS',
    'AWSALB': 'PASTE_VALUE_FROM_DEVTOOLS',
}

# Передаем cookies в заголовке Cookie HTTP-запроса
headers = {'Cookie': '; '.join(f'{name}={value}' for name, value in cookies.items())}

# Отправляем GET-запрос с cookies. Перенаправления не выполняем: иначе при устаревших
# cookies requests молча перейдет на страницу входа и получит ее с кодом 200
response = requests.get(url, headers=headers, timeout=10, allow_redirects=False)

# Проверка успешности запроса: доступ есть, только если сервер отдал саму страницу
if response.status_code == 200:
    # Вывод данных на экран
    print("Данные с защищенной страницы:")
    print(response.text)
elif response.is_redirect:
    print("Доступ не получен: сервер перенаправил на", response.headers.get('Location'))
    print("Cookies устарели или скопированы неверно — войдите на сайт заново и обновите их.")
else:
    print("Не удалось получить доступ к защищенной странице. Код ошибки:", response.status_code)
