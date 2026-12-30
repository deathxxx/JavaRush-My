# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait

# # Путь к файлу, который будет загружен
# file_path = "/path/to/your/file.txt"

# # URL страницы с формой загрузки файла
# url = "http://example.com/upload"

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Переходим на указанную страницу


# # Ожидаем, пока элемент загрузки файла станет доступным, и находим его


# # Указываем путь к файлу для загрузки


# # Находим и нажимаем кнопку отправки формы


# # Ожидаем подтверждение успешной загрузки файла


# # Проверяем текст подтверждения


# # Закрываем браузер




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

# Путь к файлу, который будет загружен
file_path = "/path/to/your/file.txt"

# URL страницы с формой загрузки файла
url = "http://example.com/upload"

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Переходим на указанную страницу
driver.get(url)

# Ожидаем, пока элемент загрузки файла станет доступным, и находим его
file_input = WebDriverWait(driver, 10).until(
    EC.presence_of_element_located((By.NAME, "fileUpload"))
)

# Указываем путь к файлу для загрузки
file_input.send_keys(file_path)

# Находим и нажимаем кнопку отправки формы
submit_button = driver.find_element(By.NAME, "submit")
submit_button.click()

# Ожидаем подтверждение успешной загрузки файла
confirmation_text = WebDriverWait(driver, 10).until(
    EC.presence_of_element_located((By.ID, "confirmation"))
)

# Проверяем текст подтверждения
assert "File uploaded successfully" in confirmation_text.text
print("File upload confirmed.")

# Закрываем браузер
driver.quit()
