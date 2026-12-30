# import time
# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие указанной страницы
# driver.get("https://example.com/dynamic-content")

# # Прокрутка страницы до конца

# while True:
#     # Прокрутка вниз


#     # Ожидание загрузки динамического контента


#     # Вычисление новой высоты страницы и сравнение с предыдущей


# # Подсчет элементов с классом "content-item"

# print("Общее количество загруженных элементов с классом 'content-item':", len(content_items))

# # Закрытие веб-драйвера
# driver.quit()



#_____________________________
import time
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие указанной страницы
driver.get("https://example.com/dynamic-content")

# Прокрутка страницы до конца
last_height = driver.execute_script("return document.body.scrollHeight")
while True:
    # Прокрутка вниз
    driver.execute_script("window.scrollTo(0, document.body.scrollHeight);")

    # Ожидание загрузки динамического контента
    time.sleep(2)  # Время ожидания может быть изменено в зависимости от условий загрузки страницы

    # Вычисление новой высоты страницы и сравнение с предыдущей
    new_height = driver.execute_script("return document.body.scrollHeight")
    if new_height == last_height:
        break
    last_height = new_height

# Подсчет элементов с классом "content-item"
content_items = driver.find_elements(By.CLASS_NAME, "content-item")
print("Общее количество загруженных элементов с классом 'content-item':", len(content_items))

# Закрытие веб-драйвера
driver.quit()
