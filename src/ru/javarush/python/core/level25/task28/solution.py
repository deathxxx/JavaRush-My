# from selenium import webdriver
# from selenium.common.exceptions import TimeoutException
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC

# # Элемент с текстом 'Continue' и предел прокруток, чтобы цикл не шел бесконечно

# MAX_SCROLLS = 20

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Открытие страницы
#     driver.get('https://example.com/dynamic_content')
#     start_url = driver.current_url

#     # Прокручиваем страницу вниз, пока не появится элемент 'Continue':
#     # после каждой прокрутки ждем его появления до 2 секунд


#     # Перед кликом ждем, пока элемент 'Continue' станет видимым и доступным для клика


#     # Ждем перехода на новую страницу


# except TimeoutException:
#     pass

# finally:
#     # Закрытие браузера
#     pass



#_____________________________
from selenium import webdriver
from selenium.common.exceptions import TimeoutException
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# Элемент с текстом 'Continue' и предел прокруток, чтобы цикл не шел бесконечно
CONTINUE_LOCATOR = (By.XPATH, "//*[normalize-space(text())='Continue']")
MAX_SCROLLS = 20

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открытие страницы
    driver.get('https://example.com/dynamic_content')
    start_url = driver.current_url

    # Прокручиваем страницу вниз, пока не появится элемент 'Continue':
    # после каждой прокрутки ждем его появления до 2 секунд
    continue_element = None
    for _ in range(MAX_SCROLLS):
        driver.execute_script("window.scrollTo(0, document.body.scrollHeight);")
        try:
            continue_element = WebDriverWait(driver, 2).until(
                EC.presence_of_element_located(CONTINUE_LOCATOR)
            )
            break
        except TimeoutException:
            continue

    if continue_element is None:
        print(f"Элемент 'Continue' не появился после {MAX_SCROLLS} прокруток")
    else:
        # Перед кликом ждем, пока элемент 'Continue' станет видимым и доступным для клика
        continue_element = WebDriverWait(driver, 10).until(EC.element_to_be_clickable(CONTINUE_LOCATOR))
        continue_element.click()

        # Ждем перехода на новую страницу
        WebDriverWait(driver, 10).until(EC.url_changes(start_url))
        print("Переход выполнен:", driver.current_url)

except TimeoutException:
    print("Элемент 'Continue' не стал доступен для клика или переход не произошел за 10 секунд")

finally:
    # Закрытие браузера
    driver.quit()
