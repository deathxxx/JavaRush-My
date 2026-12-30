# import psutil
# from selenium import webdriver

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# # Открываем веб-страницу с помощью Selenium
# driver.get("https://www.example.com")

# # Закрываем веб-драйвер, завершая сессию в браузере
# driver.quit()

# # Закрываем все процессы Chrome, которые могли остаться
# for process in psutil.process_iter(attrs=['pid', 'name']):
#     # Проверяем, если имя процесса - 'chrome'
#     if process.info['name'] == 'chrome':
#         try:
#             # Завершаем процесс

#         except (psutil.NoSuchProcess, psutil.AccessDenied, psutil.TimeoutExpired):
#             pass  # Пропускаем, если процесс уже завершен или недоступен



#_____________________________
import psutil
from selenium import webdriver

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

# Открываем веб-страницу с помощью Selenium
driver.get("https://www.example.com")

# Закрываем веб-драйвер, завершая сессию в браузере
driver.quit()

# Закрываем все процессы Chrome, которые могли остаться
for process in psutil.process_iter(attrs=['pid', 'name']):
    # Проверяем, если имя процесса - 'chrome'
    if process.info['name'] == 'chrome':
        try:
            # Завершаем процесс
            process.terminate()
            process.wait(timeout=3)  # Ждем завершения процесса
        except (psutil.NoSuchProcess, psutil.AccessDenied, psutil.TimeoutExpired):
            pass  # Пропускаем, если процесс уже завершен или недоступен
