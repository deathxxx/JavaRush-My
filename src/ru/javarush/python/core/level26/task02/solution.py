# import time

# from selenium import webdriver

# # Инициализация веб-драйвера
# driver = webdriver.Chrome()

# try:
#     # Открытие первой веб-страницы

#     print(f"Заголовок первой страницы: {title1}")

#     # Открытие новой вкладки и переход на другую веб-страницу



#     # Переключение на вторую вкладку (индекс 1)

#     print(f"Заголовок второй страницы: {title2}")

#     # Переключение обратно на первую вкладку (индекс 0)

#     print(f"Теперь на первой вкладке: {driver.title}")

# finally:
#     # Закрытие браузера
#     time.sleep(2)
#     driver.quit()





#_____________________________
import time

from selenium import webdriver

# Инициализация веб-драйвера
driver = webdriver.Chrome()

try:
    # Открытие первой веб-страницы
    driver.get('https://www.example.com')
    time.sleep(2)  # Ожидание, чтобы страница полностью загрузилась
    title1 = driver.title
    print(f"Заголовок первой страницы: {title1}")

    # Открытие новой вкладки и переход на другую веб-страницу
    driver.execute_script("window.open('https://www.python.org', '_blank');")
    time.sleep(2)  # Ожидание, чтобы новая вкладка загрузилась

    # Переключение на вторую вкладку (индекс 1)
    driver.switch_to.window(driver.window_handles[1])
    time.sleep(2)  # Ожидание загрузки страницы на новой вкладке
    title2 = driver.title
    print(f"Заголовок второй страницы: {title2}")

    # Переключение обратно на первую вкладку (индекс 0)
    driver.switch_to.window(driver.window_handles[0])
    print(f"Теперь на первой вкладке: {driver.title}")

finally:
    # Закрытие браузера
    time.sleep(2)
    driver.quit()
