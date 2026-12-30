# import requests_cache
# import requests

# # Инициализируем сессию с кэшированием (время жизни кэша — 300 секунд)
# session = requests_cache.CachedSession('posts_cache', expire_after=300)

# # Цикл для получения постов для пользователей с ID от 1 до 5
# for user_id in range(1, 6):
#     # Определяем URL и параметры запроса
#     url = "https://jsonplaceholder.typicode.com/posts"
#     params = {'userId': user_id}

#     # Выполняем GET-запрос с кэшированием
#     response = session.get(url, params=params)

#     # Проверяем, были ли данные загружены из кэша



#     # Выводим заголовки постов пользователя
#     posts = response.json()
#     for post in posts:
#         print(f"Заголовок: {post['title']}")



#_____________________________
import requests_cache
import requests

# Инициализируем сессию с кэшированием (время жизни кэша — 300 секунд)
session = requests_cache.CachedSession('posts_cache', expire_after=300)

# Цикл для получения постов для пользователей с ID от 1 до 5
for user_id in range(1, 6):
    # Определяем URL и параметры запроса
    url = "https://jsonplaceholder.typicode.com/posts"
    params = {'userId': user_id}

    # Выполняем GET-запрос с кэшированием
    response = session.get(url, params=params)

    # Проверяем, были ли данные загружены из кэша
    if response.from_cache:
        print(f"Данные для userId={user_id} получены из кэша.")
    else:
        print(f"Данные для userId={user_id} получены с сервера.")

    # Выводим заголовки постов пользователя
    posts = response.json()
    for post in posts:
        print(f"Заголовок: {post['title']}")
