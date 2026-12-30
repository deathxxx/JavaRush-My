# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу www.example.com
# driver.get("http://www.example.com")

# # Ищем первый элемент <p> на странице


# # Извлекаем текст из найденного элемента


# # Выводим текст параграфа на экран


# # Закрываем браузер
# driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу www.example.com
driver.get("http://www.example.com")

# Ищем первый элемент <p> на странице
first_paragraph = driver.find_element(By.TAG_NAME, "p")

# Извлекаем текст из найденного элемента
paragraph_text = first_paragraph.text

# Выводим текст параграфа на экран
print(paragraph_text)

# Закрываем браузер
driver.quit()
