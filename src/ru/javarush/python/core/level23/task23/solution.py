# # Импортируем библиотеку BeautifulSoup для парсинга HTML
# from bs4 import BeautifulSoup
#
# # Открываем HTML-файл для чтения содержимого
# with open('example.html', 'r', encoding='utf-8') as file:
#     content = file.read()
#
# # Создаем объект BeautifulSoup для парсинга HTML-контента
# soup = BeautifulSoup(content, 'html.parser')
#
# # Находим все теги <img> в HTML-коде
# images = soup.find_all('img')
#
# # Проходим по каждому найденному тегу <img>
# for img in images:
    # Получаем значение атрибута src (ссылка на изображение)

    # Получаем значение атрибута alt, если оно отсутствует - возвращаем None


    # Проверяем, существует ли атрибут src



#_____________________________
# Импортируем библиотеку BeautifulSoup для парсинга HTML
from bs4 import BeautifulSoup

# Открываем HTML-файл для чтения содержимого
with open('example.html', 'r', encoding='utf-8') as file:
    content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML-контента
soup = BeautifulSoup(content, 'html.parser')

# Находим все теги <img> в HTML-коде
images = soup.find_all('img')

# Проходим по каждому найденному тегу <img>
for img in images:
    # Получаем значение атрибута src (ссылка на изображение)
    src = img.get('src')
    # Получаем значение атрибута alt, если оно отсутствует - возвращаем None
    alt = img.get('alt', None)

    # Проверяем, существует ли атрибут src
    if src:
        # Если есть атрибут alt, выводим URL и текст
        if alt:
            print(f"URL изображения: {src}, Альтернативный текст: {alt}")
        else:
            # Предупреждаем, если атрибут alt отсутствует
            print(f"URL изображения: {src}, Альтернативный текст: [ВНИМАНИЕ: отсутствует атрибут alt]")
    else:
        # Если атрибут src отсутствует, выводим сообщение об ошибке
        print("Атрибут src не найден для тега <img>.")
