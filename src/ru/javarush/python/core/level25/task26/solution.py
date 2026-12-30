# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открыть веб-страницу
# driver.get('https://example.com/links_page')

# # Найти первую ссылку с текстом 'Next Page'


# # Кликнуть по ссылке


# # Закрыть браузер после перехода на новую страницу




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открыть веб-страницу
driver.get('https://example.com/links_page')

# Найти первую ссылку с текстом 'Next Page'
next_page_link = driver.find_element(By.LINK_TEXT, 'Next Page')

# Кликнуть по ссылке
next_page_link.click()

# Закрыть браузер после перехода на новую страницу
driver.quit()
