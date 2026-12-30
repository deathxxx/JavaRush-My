# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.common.action_chains import ActionChains
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC
# import time
# import random
#
# # Создание экземпляра веб-драйвера для браузера, например, Chrome
# driver = webdriver.Chrome()
#
# # Открытие веб-страницы: учебная страница проекта Selenium с кнопкой «Add a box!» (id="adder"),
# # нажатие на которую добавляет на страницу красный блок
# url = 'https://www.selenium.dev/selenium/web/dynamic.html'
# driver.get(url)


# Найдите элемент кнопки на странице


# Эмуляция перемещения мыши к кнопке


# Эмуляция нажатия на кнопку


# Проверка результата: после нажатия на странице появляется блок с id="box0"


# Закрытие браузера




#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.common.action_chains import ActionChains
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
import time
import random

# Создание экземпляра веб-драйвера для браузера, например, Chrome
driver = webdriver.Chrome()

# Открытие веб-страницы: учебная страница проекта Selenium с кнопкой «Add a box!» (id="adder"),
# нажатие на которую добавляет на страницу красный блок
url = 'https://www.selenium.dev/selenium/web/dynamic.html'
driver.get(url)
time.sleep(random.uniform(1, 3))  # Задержка от 1 до 3 секунд: человек сначала осматривает страницу

# Найдите элемент кнопки на странице
button = WebDriverWait(driver, 10).until(EC.element_to_be_clickable((By.ID, 'adder')))

# Эмуляция перемещения мыши к кнопке
actions = ActionChains(driver)
actions.move_to_element(button).perform()
time.sleep(random.uniform(1, 3))  # Задержка от 1 до 3 секунд

# Эмуляция нажатия на кнопку
button.click()
time.sleep(random.uniform(1, 3))  # Задержка от 1 до 3 секунд

# Проверка результата: после нажатия на странице появляется блок с id="box0"
WebDriverWait(driver, 10).until(EC.presence_of_element_located((By.ID, 'box0')))
print("Кнопка нажата: на странице появился новый блок")

# Закрытие браузера
driver.quit()
