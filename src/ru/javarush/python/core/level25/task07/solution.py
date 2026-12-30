# from selenium import webdriver
# from selenium.webdriver.firefox.service import Service
# from webdriver_manager.firefox import GeckoDriverManager  # Для управления версиями GeckoDriver
# from selenium.common.exceptions import WebDriverException

# # URL для перехода
# url = "https://www.example.com"

# # Браузер еще не запущен: если запуск не удастся, закрывать будет нечего
# driver = None

# try:
#     # Инициализация GeckoDriver и запуск браузера Firefox
#     service = Service(???().install())  # Автоматическая установка нужной версии GeckoDriver
#     driver = webdriver.???(service=service)

#     # Переход на указанную страницу
#     driver.get(url)

#     # Ожидание для проверки, что страница загрузилась (полезно для наблюдения за запуском браузера)
#     driver.implicitly_wait(5)

# except WebDriverException as e:
#     print("Ошибка при запуске GeckoDriver:", e)
#     print("Проверьте, что версия Firefox и GeckoDriver совместимы.")

# finally:
#     # Закрытие браузера, если он был запущен
#     if driver is not None:
#         driver.quit()



#_____________________________
from selenium import webdriver
from selenium.webdriver.firefox.service import Service
from webdriver_manager.firefox import GeckoDriverManager  # Для управления версиями GeckoDriver
from selenium.common.exceptions import WebDriverException

# URL для перехода
url = "https://www.example.com"

# Браузер еще не запущен: если запуск не удастся, закрывать будет нечего
driver = None

try:
    # Инициализация GeckoDriver и запуск браузера Firefox
    service = Service(GeckoDriverManager().install())  # Автоматическая установка нужной версии GeckoDriver
    driver = webdriver.Firefox(service=service)

    # Переход на указанную страницу
    driver.get(url)

    # Ожидание для проверки, что страница загрузилась (полезно для наблюдения за запуском браузера)
    driver.implicitly_wait(5)

except WebDriverException as e:
    print("Ошибка при запуске GeckoDriver:", e)
    print("Проверьте, что версия Firefox и GeckoDriver совместимы.")

finally:
    # Закрытие браузера, если он был запущен
    if driver is not None:
        driver.quit()
