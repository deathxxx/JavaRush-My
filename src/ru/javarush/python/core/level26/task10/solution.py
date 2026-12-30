# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Учебный сайт для веб-скрапинга: каждая цитата лежит в блоке div.quote,
# # а ее текст — в элементе span.text
# url = 'https://quotes.toscrape.com/'
# css_selector = 'div.quote span.text'

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Загрузка веб-страницы


# # Поиск элементов по CSS-селектору


# # Извлечение и вывод текстов элементов


# # Закрытие браузера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Учебный сайт для веб-скрапинга: каждая цитата лежит в блоке div.quote,
# а ее текст — в элементе span.text
url = 'https://quotes.toscrape.com/'
css_selector = 'div.quote span.text'

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Загрузка веб-страницы
driver.get(url)

# Поиск элементов по CSS-селектору. Метод find_elements_by_css_selector удален
# в Selenium 4.3, его заменяет find_elements с локатором By.CSS_SELECTOR
elements = driver.find_elements(By.CSS_SELECTOR, css_selector)

# Извлечение и вывод текстов элементов
print(f'Найдено элементов: {len(elements)}')
for element in elements:
    print(element.text)

# Закрытие браузера
driver.quit()
