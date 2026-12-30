# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait

# # Учебный сайт для тренировки автотестов. Демонстрационные имя пользователя
# # и пароль сайт сам публикует на странице входа
# login_url = 'https://the-internet.herokuapp.com/login'
# username = 'tomsmith'
# password = 'SuperSecretPassword!'

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие страницы с формой входа


# # Поиск поля для ввода имени пользователя и ввод значения


# # Поиск поля для ввода пароля и ввод значения


# # Поиск кнопки входа и нажатие на нее


# # Ждем сообщение сайта о результате входа и выводим его


# # Закрытие веб-драйвера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

# Учебный сайт для тренировки автотестов. Демонстрационные имя пользователя
# и пароль сайт сам публикует на странице входа
login_url = 'https://the-internet.herokuapp.com/login'
username = 'tomsmith'
password = 'SuperSecretPassword!'

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открытие страницы с формой входа
    driver.get(login_url)
    wait = WebDriverWait(driver, 10)

    # Поиск поля для ввода имени пользователя и ввод значения
    username_field = wait.until(EC.visibility_of_element_located((By.ID, 'username')))
    username_field.send_keys(username)

    # Поиск поля для ввода пароля и ввод значения
    password_field = driver.find_element(By.ID, 'password')
    password_field.send_keys(password)

    # Поиск кнопки входа и нажатие на нее
    login_button = driver.find_element(By.CSS_SELECTOR, "form#login button[type='submit']")
    login_button.click()

    # Ждем сообщение сайта о результате входа и выводим его
    flash = wait.until(EC.visibility_of_element_located((By.ID, 'flash')))
    print(flash.text.replace('×', '').strip())
finally:
    # Закрытие веб-драйвера
    driver.quit()
