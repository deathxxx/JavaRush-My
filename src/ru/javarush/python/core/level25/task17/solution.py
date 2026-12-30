# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Инициализация веб-драйвера (например, Chrome)
# driver = webdriver.Chrome()

# # Открытие веб-страницы
# driver.get("https://example.com")

# # Поиск элемента с текстом "Example Domain" с использованием XPath


# # Вывод текста найденного элемента


# # Закрытие браузера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Инициализация веб-драйвера (например, Chrome)
driver = webdriver.Chrome()

# Открытие веб-страницы
driver.get("https://example.com")

# Поиск элемента с текстом "Example Domain" с использованием XPath
element = driver.find_element(By.XPATH, "//*[text()='Example Domain']")

# Вывод текста найденного элемента
print(element.text)

# Закрытие браузера
driver.quit()
