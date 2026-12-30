# import time
# from pathlib import Path

# from selenium import webdriver
# from selenium.common.exceptions import NoSuchElementException
# from selenium.webdriver.common.by import By

# # Путь к HTML-странице с формой: файл report_form.html лежит рядом со скриптом


# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие HTML-страницы с формой


# # Заполнение полей формы

# # Нажатие кнопки отправки формы — только после того, как все поля заполнены




#_____________________________
import time
from pathlib import Path

from selenium import webdriver
from selenium.common.exceptions import NoSuchElementException
from selenium.webdriver.common.by import By

# Путь к HTML-странице с формой: файл report_form.html лежит рядом со скриптом
form_url = (Path(__file__).resolve().parent / 'report_form.html').as_uri()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открытие HTML-страницы с формой
    driver.get(form_url)

    # Заполнение полей формы
    try:
        name_input = driver.find_element(By.NAME, 'name')
        department_input = driver.find_element(By.NAME, 'department')
        report_input = driver.find_element(By.NAME, 'report')
    except NoSuchElementException as e:
        print("Ошибка: на странице нет одного из полей формы:", e.msg)
    else:
        name_input.send_keys('Иван Иванов')
        department_input.send_keys('Отдел разработки')
        report_input.send_keys('Сегодня я завершил работу над проектом.')

        # Нажатие кнопки отправки формы — только после того, как все поля заполнены
        try:
            submit_button = driver.find_element(By.NAME, 'submit')
        except NoSuchElementException as e:
            print("Ошибка: на странице нет кнопки отправки формы:", e.msg)
        else:
            submit_button.click()
            time.sleep(2)  # Ожидание завершения отправки формы
            print("Форма отправлена")
finally:
    driver.quit()
