# import requests
# from bs4 import BeautifulSoup
#
# # Загрузка HTML-контента с заданного URL
# response = requests.get("http://example.com")
# html_content = response.text
#
# # Анализ HTML-контента с помощью BeautifulSoup
# soup = BeautifulSoup(html_content, 'html.parser')

# Извлечение и вывод текста из тега h1


# Извлечение и вывод текста из первого тега p



#_____________________________
import requests
from bs4 import BeautifulSoup

# Загрузка HTML-контента с заданного URL
response = requests.get("http://example.com")
html_content = response.text

# Анализ HTML-контента с помощью BeautifulSoup
soup = BeautifulSoup(html_content, 'html.parser')

# Извлечение и вывод текста из тега h1
h1_text = soup.find('h1').get_text()
print("Текст заголовка h1:", h1_text)

# Извлечение и вывод текста из первого тега p
p_text = soup.find('p').get_text()
print("Текст первого параграфа:", p_text)
