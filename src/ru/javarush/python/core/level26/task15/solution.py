# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import Select, WebDriverWait

# # Учебная страница с веб-формой из документации Selenium: на ней есть выпадающий
# # список my-select, текстовая область my-textarea и кнопка Submit
# form_url = 'https://www.selenium.dev/selenium/web/web-form.html'
# option_text = 'Two'  # Текст пункта выпадающего списка
# message = 'Привет от Selenium!'  # Текст для текстовой области

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу с формой


# # Находим выпадающий список по его имени и выбираем элемент


# # Находим текстовую область по ее имени и вводим текст


# # Находим кнопку отправки формы и кликаем на нее


# # Ждем страницу подтверждения отправки формы и выводим ее сообщение


# # Закрываем браузер




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import Select, WebDriverWait

# Учебная страница с веб-формой из документации Selenium: на ней есть выпадающий
# список my-select, текстовая область my-textarea и кнопка Submit
form_url = 'https://www.selenium.dev/selenium/web/web-form.html'
option_text = 'Two'  # Текст пункта выпадающего списка
message = 'Привет от Selenium!'  # Текст для текстовой области

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()
# Окно пошире: уже 768 px Bootstrap переносит колонки, кнопка уходит за край экрана,
# и клик приходится на плавную прокрутку (ElementClickInterceptedException)
driver.set_window_size(1280, 800)

try:
    # Открываем веб-страницу с формой
    driver.get(form_url)
    wait = WebDriverWait(driver, 10)

    # Находим выпадающий список по его имени и выбираем элемент
    dropdown = Select(wait.until(EC.presence_of_element_located((By.NAME, 'my-select'))))
    dropdown.select_by_visible_text(option_text)

    # Находим текстовую область по ее имени и вводим текст
    textarea = driver.find_element(By.NAME, 'my-textarea')
    textarea.clear()
    textarea.send_keys(message)

    # Находим кнопку отправки формы и кликаем на нее
    submit_button = driver.find_element(By.CSS_SELECTOR, "button[type='submit']")
    submit_button.click()

    # Ждем страницу подтверждения отправки формы и выводим ее сообщение
    result = wait.until(EC.visibility_of_element_located((By.ID, 'message')))
    print(result.text)
finally:
    # Закрываем браузер
    driver.quit()
