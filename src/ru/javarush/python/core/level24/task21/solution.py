from bs4 import BeautifulSoup

# Загрузка HTML-файла


# Создание объекта BeautifulSoup


# Извлечение всех div с классом section


# Перебор всех найденных секций




#_____________________________
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создание объекта BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Извлечение всех div с классом section
sections = soup.find_all('div', class_='section')

# Перебор всех найденных секций
for section in sections:
    # Извлечение заголовка h2
    header = section.find('h2').text
    print(header)

    # Извлечение всех параграфов p внутри текущей секции
    paragraphs = section.find_all('p')

    # Вывод всех параграфов
    for paragraph in paragraphs:
        print(paragraph.text)
    print()  # Пустая строка после каждой секции
