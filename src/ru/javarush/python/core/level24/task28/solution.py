# import requests
#
# # Функция для отправки запроса на получение комментариев по URL
# def fetch_comments_page(url, params):
#
#
# # Функция для проверки наличия следующей страницы в данных
# def has_next_page(data):
#
#
# # Функция для обновления параметров запроса на следующую страницу
# def update_params_for_next_page(params, next_page):
#
#
# # Функция для извлечения всех комментариев с использованием постраничного запроса
# def get_all_comments(url, initial_params=None):
#     if initial_params is None:
#         initial_params = {}
#
#     comments = []
#     params = initial_params.copy()
#
#     while True:
#         data = fetch_comments_page(url, params)
#         comments.extend(data.get('comments', []))
#
#         # Проверка наличия следующей страницы
#         if not has_next_page(data):
#             break
#
#         # Обновляем параметры для следующей страницы
#         params = update_params_for_next_page(params, data['next_page'])
#
#     return comments
#
# # Функция для вывода автора и текста комментария
# def print_comment_details(comment):
#
#
# # Основная функция для загрузки и вывода всех комментариев
# def main():
#     comments_url = "https://example.com/api/comments"
#     initial_params = {'page': 1}  # Начальная страница для пагинации
#
#     all_comments = get_all_comments(comments_url, initial_params)
#
#     # Выводим автора и текст каждого комментария
#     for comment in all_comments:
#         print_comment_details(comment)
#
# main()



#_____________________________
import requests

# Функция для отправки запроса на получение комментариев по URL
def fetch_comments_page(url, params):
    response = requests.get(url, params=params)
    response.raise_for_status()
    return response.json()

# Функция для проверки наличия следующей страницы в данных
def has_next_page(data):
    return 'next_page' in data and data['next_page']

# Функция для обновления параметров запроса на следующую страницу
def update_params_for_next_page(params, next_page):
    params.update({'page': next_page})
    return params

# Функция для извлечения всех комментариев с использованием постраничного запроса
def get_all_comments(url, initial_params=None):
    if initial_params is None:
        initial_params = {}

    comments = []
    params = initial_params.copy()

    while True:
        data = fetch_comments_page(url, params)
        comments.extend(data.get('comments', []))

        # Проверка наличия следующей страницы
        if not has_next_page(data):
            break

        # Обновляем параметры для следующей страницы
        params = update_params_for_next_page(params, data['next_page'])

    return comments

# Функция для вывода автора и текста комментария
def print_comment_details(comment):
    author = comment.get('author', 'Anonymous')
    text = comment.get('text', '')
    print(f"Author: {author}")
    print(f"Comment: {text}\n")

# Основная функция для загрузки и вывода всех комментариев
def main():
    comments_url = "https://example.com/api/comments"
    initial_params = {'page': 1}  # Начальная страница для пагинации

    all_comments = get_all_comments(comments_url, initial_params)

    # Выводим автора и текст каждого комментария
    for comment in all_comments:
        print_comment_details(comment)

main()
