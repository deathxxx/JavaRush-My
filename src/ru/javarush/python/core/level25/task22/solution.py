# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Путь к странице с регистрационной формой: файл registration_form.html лежит рядом со скриптом
# form_url = (Path(__file__).resolve().parent / 'registration_form.html').as_uri()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Загружаем страницу с регистрационной формой
#     driver.get(form_url)

#     # Находим элементы формы регистрации и кнопку для отправки
#                                                                  # Поле для ввода имени
#                                                                  # Поле для ввода фамилии
#                                                                  # Поле для ввода электронной почты
#                                                                  # Поле для ввода пароля
#                                                                  # Кнопка "Зарегистрироваться"

#     # Заполняем поля формы значениями
#                                                                  # Вводим "John" в поле имени
#                                                                  # Вводим "Doe" в поле фамилии
#                                                                  # Вводим "johndoe@example.com" в поле email
#                                                                  # Вводим "SecurePassword123" в поле пароля

#     # Нажимаем кнопку "Зарегистрироваться" сразу после заполнения полей

# finally:
#     # Закрываем браузер — даже если по ходу возникла ошибка
#     driver.quit()



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By

# Путь к странице с регистрационной формой: файл registration_form.html лежит рядом со скриптом
form_url = (Path(__file__).resolve().parent / 'registration_form.html').as_uri()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Загружаем страницу с регистрационной формой
    driver.get(form_url)

    # Находим элементы формы регистрации и кнопку для отправки
    first_name_field = driver.find_element(By.ID, 'first_name')  # Поле для ввода имени
    last_name_field = driver.find_element(By.ID, 'last_name')    # Поле для ввода фамилии
    email_field = driver.find_element(By.ID, 'email')            # Поле для ввода электронной почты
    password_field = driver.find_element(By.ID, 'password')      # Поле для ввода пароля
    register_button = driver.find_element(By.ID, 'register')     # Кнопка "Зарегистрироваться"

    # Заполняем поля формы значениями
    first_name_field.send_keys('John')                           # Вводим "John" в поле имени
    last_name_field.send_keys('Doe')                             # Вводим "Doe" в поле фамилии
    email_field.send_keys('johndoe@example.com')                 # Вводим "johndoe@example.com" в поле email
    password_field.send_keys('SecurePassword123')                # Вводим "SecurePassword123" в поле пароля

    # Нажимаем кнопку "Зарегистрироваться" сразу после заполнения полей
    register_button.click()
finally:
    # Закрываем браузер — даже если по ходу возникла ошибка
    driver.quit()
