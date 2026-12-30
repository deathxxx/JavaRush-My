# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу
# driver.get("http://example.com/articles")

# # Ищем все элементы с классом "article-title"


# # Извлекаем и выводим текст каждого заголовка


# # Закрываем драйвер независимо от результата




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу
driver.get("http://example.com/articles")

# Ищем все элементы с классом "article-title"
article_titles = driver.find_elements(By.CLASS_NAME, "article-title")

# Извлекаем и выводим текст каждого заголовка
for title in article_titles:
    print(title.text)

# Закрываем драйвер независимо от результата
driver.quit()
