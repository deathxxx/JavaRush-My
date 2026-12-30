# from selenium import webdriver

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу
# driver.get("https://www.example.com")

# # Извлекаем и выводим заголовок страницы


# # Закрываем браузер




#_____________________________
from selenium import webdriver

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу
driver.get("https://www.example.com")

# Извлекаем и выводим заголовок страницы
title = driver.title
print("Заголовок страницы:", title)

# Закрываем браузер
driver.quit()
