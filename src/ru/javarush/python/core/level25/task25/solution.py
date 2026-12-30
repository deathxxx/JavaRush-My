# import time
# from selenium import webdriver

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие веб-страницы
# driver.get('https://example.com/sample_page')

# # Небольшая задержка для загрузки страницы


# # Выполнение JavaScript для прокрутки страницы до конца


# # Задержка для визуализации прокрутки (можно убрать)


# # Закрытие браузера




#_____________________________
import time
from selenium import webdriver

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие веб-страницы
driver.get('https://example.com/sample_page')

# Небольшая задержка для загрузки страницы
time.sleep(2)

# Выполнение JavaScript для прокрутки страницы до конца
driver.execute_script("window.scrollTo(0, document.body.scrollHeight);")

# Задержка для визуализации прокрутки (можно убрать)
time.sleep(2)

# Закрытие браузера
driver.quit()
