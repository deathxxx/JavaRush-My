from bs4 import BeautifulSoup

# Открываем и читаем HTML файл


# Парсим содержимое HTML


# Находим все элементы input, у которых атрибут 'name' содержит 'user'


# Извлекаем и выводим значения найденных элементов input



#_____________________________
from bs4 import BeautifulSoup

# Открываем и читаем HTML файл
with open('index.html', 'r', encoding='utf-8') as file:
    html_content = file.read()

# Парсим содержимое HTML
soup = BeautifulSoup(html_content, 'html.parser')

# Находим все элементы input, у которых атрибут 'name' содержит 'user'
user_inputs = soup.find_all('input', attrs={'name': lambda x: x and 'user' in x})

# Извлекаем и выводим значения найденных элементов input
for input_element in user_inputs:
    print(f"Name: {input_element.get('name')}, Value: {input_element.get('value')}")
