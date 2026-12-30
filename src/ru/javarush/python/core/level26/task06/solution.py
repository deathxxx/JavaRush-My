# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу
# driver.get("https://www.wikipedia.org")

# # Извлекаем все элементы с тегом a


# # Собираем все URL из атрибутов href


# # Выводим список всех найденных URL


# # Закрываем драйвер




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу
driver.get("https://www.wikipedia.org")

# Извлекаем все элементы с тегом a
links = driver.find_elements(By.TAG_NAME, 'a')

# Собираем все URL из атрибутов href
urls = [link.get_attribute('href') for link in links if link.get_attribute('href')]

# Выводим список всех найденных URL
print("Найденные URL:")
for u in urls:
    print(u)

# Закрываем драйвер
driver.quit()
