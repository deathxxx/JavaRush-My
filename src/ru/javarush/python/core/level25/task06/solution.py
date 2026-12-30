# from selenium import webdriver
# from selenium.webdriver.chrome.service import Service
# from webdriver_manager.chrome import ChromeDriverManager  # Установите библиотеку webdriver_manager для удобного управления драйвером

# # Определяем URL, который нужно открыть
# url = "https://www.example.com"

# # Автоматическая установка соответствующей версии ChromeDriver
# service = Service(???().install())
# driver = webdriver.???(service=service)

# # Переход на указанную страницу
# driver.get(url)

# # Ожидание для проверки, что страница загрузилась (можно использовать для наблюдения за запуском браузера)
# driver.implicitly_wait(5)

# # Закрытие браузера
# driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.chrome.service import Service
from webdriver_manager.chrome import ChromeDriverManager  # Установите библиотеку webdriver_manager для удобного управления драйвером

# Определяем URL, который нужно открыть
url = "https://www.example.com"

# Автоматическая установка соответствующей версии ChromeDriver
service = Service(ChromeDriverManager().install())
driver = webdriver.Chrome(service=service)

# Переход на указанную страницу
driver.get(url)

# Ожидание для проверки, что страница загрузилась (можно использовать для наблюдения за запуском браузера)
driver.implicitly_wait(5)

# Закрытие браузера
driver.quit()
