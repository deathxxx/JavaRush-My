# import json
# import threading
# from http.server import HTTPServer, BaseHTTPRequestHandler
# from requests_html import HTMLSession
#
# # Пример страницы с динамическим контентом: в исходном HTML элемента с id 'dynamic-content' нет.
# # После загрузки страницы JavaScript запрашивает данные у сервера и создает этот элемент.
# PAGE = """<!DOCTYPE html>
# <html>
# <head><meta charset="utf-8"><title>Динамический контент</title></head>
# <body>
# <h1>Пример страницы с динамическим контентом</h1>
# <script>
#   fetch('/api/message')
#     .then(response => response.json())
#     .then(data => {
#       const element = document.createElement('div');
#       element.id = 'dynamic-content';
#       element.textContent = data.text;
#       document.body.appendChild(element);
#     });
# </script>
# </body>
# </html>"""
#
# MESSAGE = {'text': 'Этот текст загружен через JavaScript после загрузки страницы'}
#
#
# # Обработчик запросов: страница по адресу '/', данные для JavaScript по адресу '/api/message'
# class ExampleHandler(BaseHTTPRequestHandler):
#     def do_GET(self):
#         if self.path == '/':
#             body, content_type = PAGE.encode('utf-8'), 'text/html; charset=utf-8'
#         elif self.path == '/api/message':
#             body, content_type = json.dumps(MESSAGE).encode('utf-8'), 'application/json'
#         else:
#             self.send_error(404)
#             return
#         self.send_response(200)
#         self.send_header('Content-Type', content_type)
#         self.send_header('Content-Length', str(len(body)))
#         self.end_headers()
#         self.wfile.write(body)
#
#     def log_message(self, format, *args):
#         pass  # не засоряем консоль журналом запросов
#
#
# # Запускаем веб-сервер с примером страницы в фоновом потоке (порт выбирается свободный)
# server = HTTPServer(('127.0.0.1', 0), ExampleHandler)
# threading.Thread(target=server.serve_forever, daemon=True).start()
#
# # URL страницы с динамическим контентом, загружаемым через JavaScript
# url = f'http://127.0.0.1:{server.server_port}/'
#
# # Создаем сессию для выполнения HTTP-запросов и рендеринга
# session = HTMLSession()
# response = session.get(url)
#
# # До выполнения JavaScript элемента с динамическим контентом на странице еще нет
#
#
# # Выполняем JavaScript на странице для загрузки динамического контента
# # (sleep дает скрипту страницы время получить данные и добавить элемент)
#
#
# # Извлекаем текст из элемента с id 'dynamic-content'
#
#
# # Выводим извлеченный динамический контент
#
#
# # Закрываем сессию (и запущенный для рендеринга браузер) и останавливаем сервер
# session.close()
# server.shutdown()



#_____________________________
import json
import threading
from http.server import HTTPServer, BaseHTTPRequestHandler
from requests_html import HTMLSession

# Пример страницы с динамическим контентом: в исходном HTML элемента с id 'dynamic-content' нет.
# После загрузки страницы JavaScript запрашивает данные у сервера и создает этот элемент.
PAGE = """<!DOCTYPE html>
<html>
<head><meta charset="utf-8"><title>Динамический контент</title></head>
<body>
<h1>Пример страницы с динамическим контентом</h1>
<script>
  fetch('/api/message')
    .then(response => response.json())
    .then(data => {
      const element = document.createElement('div');
      element.id = 'dynamic-content';
      element.textContent = data.text;
      document.body.appendChild(element);
    });
</script>
</body>
</html>"""

MESSAGE = {'text': 'Этот текст загружен через JavaScript после загрузки страницы'}


# Обработчик запросов: страница по адресу '/', данные для JavaScript по адресу '/api/message'
class ExampleHandler(BaseHTTPRequestHandler):
    def do_GET(self):
        if self.path == '/':
            body, content_type = PAGE.encode('utf-8'), 'text/html; charset=utf-8'
        elif self.path == '/api/message':
            body, content_type = json.dumps(MESSAGE).encode('utf-8'), 'application/json'
        else:
            self.send_error(404)
            return
        self.send_response(200)
        self.send_header('Content-Type', content_type)
        self.send_header('Content-Length', str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def log_message(self, format, *args):
        pass  # не засоряем консоль журналом запросов


# Запускаем веб-сервер с примером страницы в фоновом потоке (порт выбирается свободный)
server = HTTPServer(('127.0.0.1', 0), ExampleHandler)
threading.Thread(target=server.serve_forever, daemon=True).start()

# URL страницы с динамическим контентом, загружаемым через JavaScript
url = f'http://127.0.0.1:{server.server_port}/'

# Создаем сессию для выполнения HTTP-запросов и рендеринга
session = HTMLSession()
response = session.get(url)

# До выполнения JavaScript элемента с динамическим контентом на странице еще нет
print('До выполнения JavaScript элемент найден:', response.html.find('#dynamic-content', first=True) is not None)

# Выполняем JavaScript на странице для загрузки динамического контента
# (sleep дает скрипту страницы время получить данные и добавить элемент)
response.html.render(sleep=2)

# Извлекаем текст из элемента с id 'dynamic-content'
element = response.html.find('#dynamic-content', first=True)

# Выводим извлеченный динамический контент
if element is not None:
    print(element.text)
else:
    print("Элемент с id 'dynamic-content' не найден")

# Закрываем сессию (и запущенный для рендеринга браузер) и останавливаем сервер
session.close()
server.shutdown()
