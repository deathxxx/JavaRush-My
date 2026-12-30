# from selenium import webdriver
# from selenium.common.exceptions import TimeoutException
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Открытие веб-страницы
#     driver.get('https://example.com/scroll_and_click')

#     # Прокрутка страницы до самого низа


#     # Явное ожидание появления ссылок 'Load More': получаем список всех найденных ссылок


#     # Клик по первой обнаруженной ссылке 'Load More', как только она станет доступна для клика


# except TimeoutException:
#     # Ссылки так и не появились за время ожидания — сообщаем об этом без падения
#     pass

# finally:
#     # Закрытие браузера
#     pass



#_____________________________
from selenium import webdriver
from selenium.common.exceptions import TimeoutException
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открытие веб-страницы
    driver.get('https://example.com/scroll_and_click')

    # Прокрутка страницы до самого низа
    driver.execute_script("window.scrollTo(0, document.body.scrollHeight);")

    # Явное ожидание появления ссылок 'Load More': получаем список всех найденных ссылок
    wait = WebDriverWait(driver, 10)
    load_more_links = wait.until(EC.presence_of_all_elements_located((By.LINK_TEXT, 'Load More')))
    print(f"Найдено ссылок 'Load More': {len(load_more_links)}")

    # Клик по первой обнаруженной ссылке 'Load More', как только она станет доступна для клика
    first_link = wait.until(EC.element_to_be_clickable(load_more_links[0]))
    first_link.click()

except TimeoutException:
    # Ссылки так и не появились за время ожидания — сообщаем об этом без падения
    print("Ссылки 'Load More' не появились за 10 секунд")

finally:
    # Закрытие браузера
    driver.quit()
