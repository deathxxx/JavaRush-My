# from selenium import webdriver

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие начальной страницы
# driver.get('https://www.example.com')

# # Переход на другую страницу
# driver.get('https://www.example.org')

# # Возврат на предыдущую страницу


# # Повторный переход вперед


# # Закрытие браузера




#_____________________________
from selenium import webdriver

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие начальной страницы
driver.get('https://www.example.com')

# Переход на другую страницу
driver.get('https://www.example.org')

# Возврат на предыдущую страницу
driver.back()

# Повторный переход вперед
driver.forward()

# Закрытие браузера
driver.quit()
