# import subprocess
# import sys

# # Установка Selenium и webdriver-manager в текущее окружение Python


# from selenium import webdriver
# from selenium.webdriver.chrome.service import Service
# from webdriver_manager.chrome import ChromeDriverManager

# # Установка и настройка веб-драйвера Chrome
# driver_service = Service(ChromeDriverManager().install())

# # Инициализация браузера с использованием Selenium


# # Открытие указанной веб-страницы







#_____________________________
import subprocess
import sys

# Установка Selenium и webdriver-manager в текущее окружение Python
# (если библиотеки уже установлены, pip ответит "Requirement already satisfied")
subprocess.check_call([sys.executable, "-m", "pip", "install", "selenium", "webdriver-manager"])

from selenium import webdriver
from selenium.webdriver.chrome.service import Service
from webdriver_manager.chrome import ChromeDriverManager

# Установка и настройка веб-драйвера Chrome
driver_service = Service(ChromeDriverManager().install())

# Инициализация браузера с использованием Selenium
# (detach оставляет браузер открытым и после завершения программы)
options = webdriver.ChromeOptions()
options.add_experimental_option("detach", True)
driver = webdriver.Chrome(service=driver_service, options=options)

# Открытие указанной веб-страницы
driver.get("http://example.com")
