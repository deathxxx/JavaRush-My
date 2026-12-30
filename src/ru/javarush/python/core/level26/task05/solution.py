# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу по переданному URL
# driver.get("https://www.wikipedia.org")

# # Ищем первый элемент с тегом <h1> и извлекаем его текст


# # Выводим текст элемента h1


# # Закрываем браузер
# driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу по переданному URL
driver.get("https://www.wikipedia.org")

# Ищем первый элемент с тегом <h1> и извлекаем его текст
h1_text = driver.find_element(By.TAG_NAME, 'h1').text

# Выводим текст элемента h1
print(h1_text)

# Закрываем браузер
driver.quit()
