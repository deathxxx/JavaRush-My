# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открыть веб-страницу с формой


# # Явное ожидание загрузки динамического поля с id "dynamic_form_field"


# # Ввод текста в поле


# # Явное ожидание появления кнопки с id "submit_button"


# # Клик по кнопке отправки формы


# # Явное ожидание появления сообщения об успешной отправке


# # Получение и вывод текста сообщения об успешной отправке формы


# # Закрытие браузера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открыть веб-страницу с формой
# driver.get('https://www.kg')
driver.get('URL_OF_THE_PAGE_WITH_FORM')

# Явное ожидание загрузки динамического поля с id "dynamic_form_field"
dynamic_field = WebDriverWait(driver, 10).until(
    EC.presence_of_element_located((By.ID, 'dynamic_form_field'))
)

# Ввод текста в поле
dynamic_field.send_keys('Автоматизированный ввод')

# Явное ожидание появления кнопки с id "submit_button"
submit_button = WebDriverWait(driver, 10).until(
    EC.element_to_be_clickable((By.ID, 'submit_button'))
)

# Клик по кнопке отправки формы
submit_button.click()

# Явное ожидание появления сообщения об успешной отправке
success_message = WebDriverWait(driver, 10).until(
    EC.presence_of_element_located((By.ID, 'success_message'))
)

# Получение и вывод текста сообщения об успешной отправке формы
print(success_message.text)

# Закрытие браузера
driver.quit()
