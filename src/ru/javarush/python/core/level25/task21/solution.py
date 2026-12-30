# import time
# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Путь к локальной веб-странице с формой: файл form.html лежит рядом со скриптом
# form_url = (Path(__file__).resolve().parent / "form.html").as_uri()

# # Настраиваем веб-драйвер для работы с браузером Chrome
# driver = webdriver.Chrome()

# try:
#     # Загружаем локально сохраненную веб-страницу с формой
#     driver.get(form_url)

#     # Находим текстовые поля по их идентификаторам
#                         # Поле для ввода имени
#                         # Поле для ввода фамилии

#     # Вводим первый набор данных (имя и фамилия)
#                         # Вводим "John" в поле имени
#                         # Вводим "Doe" в поле фамилии

#     # Делаем паузу на 2 секунды, чтобы увидеть введенные данные
#     time.sleep(2)

#     # Очищаем текстовые поля
#                         # Очищаем поле имени
#                         # Очищаем поле фамилии

#     # Делаем паузу на 2 секунды, чтобы увидеть очищенные поля
#     time.sleep(2)

#     # Вводим второй набор данных (другое имя и фамилия)
#                         # Вводим "Jane" в поле имени
#                         # Вводим "Smith" в поле фамилии

#     # Делаем паузу на 2 секунды, чтобы увидеть введенный второй набор данных
#     time.sleep(2)
# finally:
#     # Закрываем браузер — даже если по ходу возникла ошибка
#     driver.quit()



#_____________________________
import time
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By

# Путь к локальной веб-странице с формой: файл form.html лежит рядом со скриптом
form_url = (Path(__file__).resolve().parent / "form.html").as_uri()

# Настраиваем веб-драйвер для работы с браузером Chrome
driver = webdriver.Chrome()

try:
    # Загружаем локально сохраненную веб-страницу с формой
    driver.get(form_url)

    # Находим текстовые поля по их идентификаторам
    first_name_field = driver.find_element(By.ID, "first_name")  # Поле для ввода имени
    last_name_field = driver.find_element(By.ID, "last_name")    # Поле для ввода фамилии

    # Вводим первый набор данных (имя и фамилия)
    first_name_field.send_keys("John")  # Вводим "John" в поле имени
    last_name_field.send_keys("Doe")    # Вводим "Doe" в поле фамилии

    # Делаем паузу на 2 секунды, чтобы увидеть введенные данные
    time.sleep(2)

    # Очищаем текстовые поля
    first_name_field.clear()  # Очищаем поле имени
    last_name_field.clear()   # Очищаем поле фамилии

    # Делаем паузу на 2 секунды, чтобы увидеть очищенные поля
    time.sleep(2)

    # Вводим второй набор данных (другое имя и фамилия)
    first_name_field.send_keys("Jane")  # Вводим "Jane" в поле имени
    last_name_field.send_keys("Smith")  # Вводим "Smith" в поле фамилии

    # Делаем паузу на 2 секунды, чтобы увидеть введенный второй набор данных
    time.sleep(2)
finally:
    # Закрываем браузер — даже если по ходу возникла ошибка
    driver.quit()
