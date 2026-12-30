# from bs4 import BeautifulSoup
#
# # Открываем HTML файл и читаем его содержимое
# with open('document.html', 'r', encoding='utf-8') as file:
#     html_content = file.read()
#
# # Создаем объект BeautifulSoup для парсинга HTML
# soup = BeautifulSoup(html_content, 'html.parser')

# Находим первый элемент <p>


# Извлекаем и выводим текстовое содержимое найденного элемента <p>



#_____________________________
from bs4 import BeautifulSoup

# Открываем HTML файл и читаем его содержимое
with open('document.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup для парсинга HTML
soup = BeautifulSoup(html_content, 'html.parser')

# Находим первый элемент <p>
first_paragraph = soup.find('p')

# Извлекаем и выводим текстовое содержимое найденного элемента <p>
if first_paragraph:
    print(first_paragraph.get_text())
