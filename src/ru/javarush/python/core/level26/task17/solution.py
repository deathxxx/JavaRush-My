# import time
# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()
# driver.get('https://example.com/login')

# # Невероятно важно подождать, чтобы элементы загрузились


# # Поиск поля для логина и ввод логина


# # Поиск поля для пароля и ввод пароля


# # Поиск кнопки входа и её нажатие


# # Подождите немного, чтобы увидеть, что произошло


# # Закрытие браузера



#_____________________________
import time
from selenium import webdriver
from selenium.webdriver.common.by import By

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()
driver.get('https://example.com/login')

# Невероятно важно подождать, чтобы элементы загрузились
time.sleep(3)

# Поиск поля для логина и ввод логина
login_field = driver.find_element(By.NAME, 'username')
login_field.send_keys('test_user')

# Поиск поля для пароля и ввод пароля
password_field = driver.find_element(By.NAME, 'password')
password_field.send_keys('test_password')

# Поиск кнопки входа и её нажатие
login_button = driver.find_element(By.NAME, 'login')  
login_button.click()

# Подождите немного, чтобы увидеть, что произошло
time.sleep(5)

# Закрытие браузера
driver.quit()
