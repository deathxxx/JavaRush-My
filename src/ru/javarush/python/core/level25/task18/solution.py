# import time

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие веб-страницы
# driver.get("https://example.com")

# # Небольшая задержка для загрузки страницы полностью


# # Поиск элемента с текстом "More information..." с помощью CSS-селектора


# # Вывод текста найденного элемента на экран


# # Закрытие браузера




#_____________________________
import time

from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие веб-страницы
driver.get("https://example.com")

# Небольшая задержка для загрузки страницы полностью
time.sleep(2)

# Поиск элемента с текстом "More information..." с помощью CSS-селектора
element = driver.find_element(By.CSS_SELECTOR, 'a[href="https://www.iana.org/domains/example"]')

# Вывод текста найденного элемента на экран
print(element.text)

# Закрытие браузера
driver.quit()
