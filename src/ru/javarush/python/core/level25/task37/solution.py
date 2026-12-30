# Импортируем библиотеку для управления веб-браузером
from selenium import webdriver

# Инициализация веб-драйвера
driver = webdriver.Chrome()

# Открытие указанного URL
driver.get("http://example.com")

# Закрытие браузера и завершение сессии
driver.quit()
