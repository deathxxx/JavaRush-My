# from bs4 import BeautifulSoup
#
# # Загрузка HTML-файла
# with open('example.html', 'r', encoding='utf-8') as file:
#     html_content = file.read()
#
# # Создаем объект BeautifulSoup


# Находим все строки таблицы


# Итерируем по строкам и ячейкам, извлекая текст

        # Используем .get_text() с параметром strip=True для извлечения только текста, игнорируя вложенные теги



#_____________________________
from bs4 import BeautifulSoup

# Загрузка HTML-файла
with open('example.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Создаем объект BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Находим все строки таблицы
rows = soup.find_all('tr')

# Итерируем по строкам и ячейкам, извлекая текст
for row in rows:
    cells = row.find_all('td')
    for cell in cells:
        # Используем .get_text() с параметром strip=True для извлечения только текста, игнорируя вложенные теги
        cell_text = cell.get_text(strip=True)
        print(cell_text)
