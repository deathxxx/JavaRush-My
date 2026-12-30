# from selenium import webdriver

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем страницу www.example.com
# driver.get("http://www.example.com")

# # Извлекаем заголовок страницы


# # Закрываем браузер




#_____________________________
from selenium import webdriver

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем страницу www.example.com
driver.get("http://www.example.com")

# Извлекаем заголовок страницы
title = driver.title
print("Заголовок страницы:", title)

# Закрываем браузер
driver.quit()
