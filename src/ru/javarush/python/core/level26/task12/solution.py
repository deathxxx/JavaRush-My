# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.common.exceptions import TimeoutException

# # URL страницы и ID кнопки: на этой странице кнопка "visibleAfter"
# # появляется только через 5 секунд после загрузки
# url = "https://demoqa.com/dynamic-properties"
# button_id = "visibleAfter"
# wait_time = 10  # Время ожидания кнопки в секундах

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()
# # В узком окне кнопка оказывается у края страницы и клик по ней перехватывают другие элементы
# driver.set_window_size(1280, 800)

# try:
#     # Открываем URL


#     # Устанавливаем ожидание появления кнопки


#     # Ожидаем появления кнопки с указанным ID и кликаем на нее


# except :
#     # Выводим сообщение, если кнопка не появилась в течение заданного времени


# finally:
#     # Закрываем веб-драйвер
#     driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC
from selenium.common.exceptions import TimeoutException

# URL страницы и ID кнопки: на этой странице кнопка "visibleAfter"
# появляется только через 5 секунд после загрузки
url = "https://demoqa.com/dynamic-properties"
button_id = "visibleAfter"
wait_time = 10  # Время ожидания кнопки в секундах

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()
# В узком окне кнопка оказывается у края страницы и клик по ней перехватывают другие элементы
driver.set_window_size(1280, 800)

try:
    # Открываем URL
    driver.get(url)

    # Устанавливаем ожидание появления кнопки
    wait = WebDriverWait(driver, wait_time)

    # Ожидаем появления кнопки с указанным ID и кликаем на нее
    button = wait.until(EC.element_to_be_clickable((By.ID, button_id)))
    button.click()
    print(f"Кнопка с ID '{button_id}' появилась, клик выполнен.")

except TimeoutException:
    # Выводим сообщение, если кнопка не появилась в течение заданного времени
    print(f"Кнопка с ID '{button_id}' не появилась в течение {wait_time} секунд.")

finally:
    # Закрываем веб-драйвер
    driver.quit()
