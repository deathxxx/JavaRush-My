# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.common.keys import Keys

# # Учебная страница с веб-формой из документации Selenium. На ней есть текстовое
# # поле (name="my-text", id="my-text-id"), радиокнопки (id="my-radio-1", "my-radio-2"),
# # флажки (id="my-check-1", "my-check-2") и кнопка Submit. После отправки формы
# # открывается страница submitted-form.html
# form_url = 'https://www.selenium.dev/selenium/web/web-form.html'

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открытие веб-страницы формы опроса


# # Явное ожидание загрузки текстового поля


# # Ввод текста в текстовое поле


# # Поиск и выбор радиокнопки


# # Поиск и выбор флажка


# # Поиск кнопки отправки и отправка формы


# # Закрытие веб-драйвера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.common.keys import Keys

# Учебная страница с веб-формой из документации Selenium. На ней есть текстовое
# поле (name="my-text", id="my-text-id"), радиокнопки (id="my-radio-1", "my-radio-2"),
# флажки (id="my-check-1", "my-check-2") и кнопка Submit. После отправки формы
# открывается страница submitted-form.html
form_url = 'https://www.selenium.dev/selenium/web/web-form.html'

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открытие веб-страницы формы опроса
driver.get(form_url)

# Явное ожидание загрузки текстового поля
text_field = WebDriverWait(driver, 10).until(
    EC.presence_of_element_located((By.NAME, 'my-text'))
)

# Ввод текста в текстовое поле
text_field.send_keys('Ваш ответ')

# Поиск и выбор радиокнопки
radio_button = driver.find_element(By.ID, 'my-radio-2')
radio_button.click()

# Поиск и выбор флажка
checkbox = driver.find_element(By.ID, 'my-check-2')
checkbox.click()

# Поиск кнопки отправки и отправка формы
submit_button = driver.find_element(By.CSS_SELECTOR, "button[type='submit']")
submit_button.send_keys(Keys.RETURN)
WebDriverWait(driver, 10).until(EC.url_contains('submitted-form'))

# Закрытие веб-драйвера
driver.quit()
