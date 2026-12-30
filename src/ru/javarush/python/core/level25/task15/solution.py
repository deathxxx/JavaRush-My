# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC

# # Страница с кнопкой лежит рядом со скриптом: index.html с кнопкой `submit-btn`,
# # которая ведет на result.html с заголовком `h1`
# page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Открываем веб-страницу с кнопкой
#     driver.get(page_url)
#     wait = WebDriverWait(driver, 10)

#     # Находим кнопку с классом `submit-btn` и кликаем по ней


#     # Ждем, пока браузер уйдет со страницы с кнопкой


#     # Извлекаем текст из заголовка с тегом `h1` на следующей странице


# finally:
#     # Завершаем сеанс работы браузера — даже если что-то пошло не так
#     pass



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# Страница с кнопкой лежит рядом со скриптом: index.html с кнопкой `submit-btn`,
# которая ведет на result.html с заголовком `h1`
page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открываем веб-страницу с кнопкой
    driver.get(page_url)
    wait = WebDriverWait(driver, 10)

    # Находим кнопку с классом `submit-btn` и кликаем по ней
    submit_button = wait.until(EC.element_to_be_clickable((By.CLASS_NAME, "submit-btn")))
    submit_button.click()

    # Ждем, пока браузер уйдет со страницы с кнопкой
    wait.until(EC.staleness_of(submit_button))

    # Извлекаем текст из заголовка с тегом `h1` на следующей странице
    header = wait.until(EC.visibility_of_element_located((By.TAG_NAME, "h1")))
    print(header.text)
finally:
    # Завершаем сеанс работы браузера — даже если что-то пошло не так
    driver.quit()
