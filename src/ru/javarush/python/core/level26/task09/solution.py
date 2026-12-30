# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Загружаем веб-страницу
# driver.get("http://example.com")

# # Находим элемент по его ID и получаем его текст


# # Выводим текст элемента


# # Закрываем WebDriver




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By

def get_element_text_by_id(url, element_id):
    # Создаем экземпляр драйвера браузера
    driver = webdriver.Chrome()

    # Загружаем веб-страницу
    driver.get(url)

    # Находим элемент по его ID и получаем его текст
    element_text = driver.find_element(By.ID, element_id).text

    # Закрываем WebDriver
    driver.quit()

    # Возвращаем текст элемента
    return element_text


# Пример использования функции
url = "http://example.com"
element_id = "exampleId"  # Замените на нужный ID элемента
element_text = get_element_text_by_id(url, element_id)
print(element_text)
