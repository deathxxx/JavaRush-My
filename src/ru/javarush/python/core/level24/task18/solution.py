# from requests_html import HTMLSession
#
# # URL страницы с новостными элементами (замените 'your_url_here' на фактический URL)
# url = 'your_url_here'
#
# # Создаем сессию для выполнения HTTP-запросов и рендеринга
# session = HTMLSession()
# response = session.get(url)

# Выполняем прокрутку страницы для подгрузки контента


# Извлекаем текст элементов с классом 'news-item'




#_____________________________
from requests_html import HTMLSession

# URL страницы с новостными элементами (замените 'your_url_here' на фактический URL)
url = 'your_url_here'

# Создаем сессию для выполнения HTTP-запросов и рендеринга
session = HTMLSession()
response = session.get(url)

# Выполняем прокрутку страницы для подгрузки контента
# Один вызов render: страница загружается в браузере один раз и прокручивается
# scroll_count раз с паузой sleep после каждой прокрутки, чтобы лента успела подгрузиться.
# Повторный вызов render загрузил бы страницу заново и потерял подгруженные элементы.
scroll_count = 5
response.html.render(scrolldown=scroll_count, sleep=1)

# Извлекаем текст элементов с классом 'news-item'
news_items = response.html.find('.news-item')
for item in news_items:
    print(item.text)  # Выводим текст каждого новостного элемента
