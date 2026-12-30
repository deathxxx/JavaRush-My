# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие веб-страницы
# driver.get('http://example.com')  # Замените 'http://example.com' на URL нужной страницы

# # Ожидание появления элемента с id "dynamic_element"


# # Извлечение текста элемента и вывод его на экран


# # Закрытие драйвера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие веб-страницы
driver.get('http://example.com')  # Замените 'http://example.com' на URL нужной страницы

# Ожидание появления элемента с id "dynamic_element"
dynamic_element = WebDriverWait(driver, 10).until(
    EC.presence_of_element_located((By.ID, "dynamic_element"))
)

# Извлечение текста элемента и вывод его на экран
print(dynamic_element.text)

# Закрытие драйвера
driver.quit()
