# import shutil

# from selenium import webdriver
# from selenium.webdriver.chrome.service import Service as ChromeService
# from selenium.webdriver.firefox.service import Service as FirefoxService
# from webdriver_manager.chrome import ChromeDriverManager
# from webdriver_manager.firefox import GeckoDriverManager
# from selenium.common.exceptions import WebDriverException

# # URL для перехода
# URL = "https://www.example.com"

# # Инструкции по установке для Chrome
# CHROME_INSTALL_INSTRUCTIONS = """
# Не удалось запустить Chrome. Возможная причина — несовместимость версий Chrome и ChromeDriver.
# Убедитесь, что Chrome установлен и его версия совместима с ChromeDriver.
# 1. Чтобы найти версию Chrome, откройте Chrome и перейдите в 'Настройки' -> 'О Chrome'.
# 2. Скачайте совместимую версию ChromeDriver отсюда: https://sites.google.com/chromium.org/driver/
# 3. Убедитесь, что драйвер находится в PATH или укажите его путь при инициализации драйвера.
# """

# CHROME_DOWNLOAD_INSTRUCTIONS = """
# Проблема с установкой ChromeDriver.
# 1. Убедитесь, что у вас есть доступ в Интернет для автоматической установки.
# 2. Если проблема не решается, скачайте ChromeDriver вручную с https://sites.google.com/chromium.org/driver/
# 3. Поместите драйвер в PATH или укажите путь при запуске программы.
# """

# # Инструкции по установке для Firefox
# FIREFOX_INSTALL_INSTRUCTIONS = """
# Не удалось запустить Firefox. Возможная причина — несовместимость версий Firefox и GeckoDriver.
# Убедитесь, что Firefox установлен и его версия совместима с GeckoDriver.
# 1. Чтобы найти версию Firefox, откройте Firefox и перейдите в 'Справка' -> 'О Firefox'.
# 2. Скачайте совместимую версию GeckoDriver отсюда: https://github.com/mozilla/geckodriver/releases
# 3. Убедитесь, что драйвер находится в PATH или укажите его путь при инициализации драйвера.
# """

# FIREFOX_DOWNLOAD_INSTRUCTIONS = """
# Проблема с установкой GeckoDriver.
# 1. Убедитесь, что у вас есть доступ в Интернет для автоматической установки.
# 2. Если проблема не решается, скачайте GeckoDriver вручную с https://github.com/mozilla/geckodriver/releases
# 3. Поместите драйвер в PATH или укажите путь при запуске программы.
# """

# def check_drivers():
#     """Проверка наличия драйверов Chrome и Firefox до запуска любого браузера."""


# def setup_chrome():
#     """Инициализация ChromeDriver с обработкой ошибок и инструкцией по установке драйвера."""
#     try:



#     except WebDriverException as e:
#         print("Ошибка при запуске Chrome:", e)
#         print(CHROME_INSTALL_INSTRUCTIONS)
#     except Exception as e:
#         print("Ошибка при установке ChromeDriver:", e)
#         print(CHROME_DOWNLOAD_INSTRUCTIONS)
#     return None

# def setup_firefox():
#     """Инициализация GeckoDriver с обработкой ошибок и инструкцией по установке драйвера."""
#     try:
#         service = FirefoxService(GeckoDriverManager().install())
#         driver = webdriver.Firefox(service=service)
#         print("Firefox успешно запущен.")
#         return driver





# def main():
#     # Проверяем драйверы обоих браузеров до запуска любого из них


#     # Попытка запуска Chrome
#     driver = setup_chrome()

#     # Если Chrome недоступен, попробуем запустить Firefox
#     if not driver:
#         driver = setup_firefox()

#     # Переход на сайт и завершение работы браузера
#     if driver:
#         try:
#             driver.get(URL)
#             print("Успешно открыта страница:", URL)
#         finally:
#             driver.quit()
#             print("Браузер закрыт.")
#     else:
#         print("Не удалось запустить ни Chrome, ни Firefox. Проверьте установку драйверов и браузеров.")

# main()



#_____________________________
import shutil

from selenium import webdriver
from selenium.webdriver.chrome.service import Service as ChromeService
from selenium.webdriver.firefox.service import Service as FirefoxService
from webdriver_manager.chrome import ChromeDriverManager
from webdriver_manager.firefox import GeckoDriverManager
from selenium.common.exceptions import WebDriverException

# URL для перехода
URL = "https://www.example.com"

# Инструкции по установке для Chrome
CHROME_INSTALL_INSTRUCTIONS = """
Не удалось запустить Chrome. Возможная причина — несовместимость версий Chrome и ChromeDriver.
Убедитесь, что Chrome установлен и его версия совместима с ChromeDriver.
1. Чтобы найти версию Chrome, откройте Chrome и перейдите в 'Настройки' -> 'О Chrome'.
2. Скачайте совместимую версию ChromeDriver отсюда: https://sites.google.com/chromium.org/driver/
3. Убедитесь, что драйвер находится в PATH или укажите его путь при инициализации драйвера.
"""

CHROME_DOWNLOAD_INSTRUCTIONS = """
Проблема с установкой ChromeDriver.
1. Убедитесь, что у вас есть доступ в Интернет для автоматической установки.
2. Если проблема не решается, скачайте ChromeDriver вручную с https://sites.google.com/chromium.org/driver/
3. Поместите драйвер в PATH или укажите путь при запуске программы.
"""

# Инструкции по установке для Firefox
FIREFOX_INSTALL_INSTRUCTIONS = """
Не удалось запустить Firefox. Возможная причина — несовместимость версий Firefox и GeckoDriver.
Убедитесь, что Firefox установлен и его версия совместима с GeckoDriver.
1. Чтобы найти версию Firefox, откройте Firefox и перейдите в 'Справка' -> 'О Firefox'.
2. Скачайте совместимую версию GeckoDriver отсюда: https://github.com/mozilla/geckodriver/releases
3. Убедитесь, что драйвер находится в PATH или укажите его путь при инициализации драйвера.
"""

FIREFOX_DOWNLOAD_INSTRUCTIONS = """
Проблема с установкой GeckoDriver.
1. Убедитесь, что у вас есть доступ в Интернет для автоматической установки.
2. Если проблема не решается, скачайте GeckoDriver вручную с https://github.com/mozilla/geckodriver/releases
3. Поместите драйвер в PATH или укажите путь при запуске программы.
"""

def check_drivers():
    """Проверяет наличие драйверов Chrome и Firefox до запуска любого браузера.

    Если драйвер не найден в PATH, выводит инструкцию по его установке. Автоматическую
    установку дальше пробуют setup_chrome и setup_firefox через менеджер драйверов.
    """
    checks = [
        ("Chrome", "chromedriver", CHROME_INSTALL_INSTRUCTIONS),
        ("Firefox", "geckodriver", FIREFOX_INSTALL_INSTRUCTIONS),
    ]
    for browser, driver_name, instructions in checks:
        if shutil.which(driver_name) is None:
            print(f"Драйвер {driver_name} для {browser} не найден в PATH. Попробуем установить его автоматически.")
            print(instructions)
        else:
            print(f"Драйвер {driver_name} для {browser} найден.")

def setup_chrome():
    """Инициализация ChromeDriver с обработкой ошибок и инструкцией по установке драйвера."""
    try:
        service = ChromeService(ChromeDriverManager().install())
        driver = webdriver.Chrome(service=service)
        print("Chrome успешно запущен.")
        return driver
    except WebDriverException as e:
        print("Ошибка при запуске Chrome:", e)
        print(CHROME_INSTALL_INSTRUCTIONS)
    except Exception as e:
        print("Ошибка при установке ChromeDriver:", e)
        print(CHROME_DOWNLOAD_INSTRUCTIONS)
    return None

def setup_firefox():
    """Инициализация GeckoDriver с обработкой ошибок и инструкцией по установке драйвера."""
    try:
        service = FirefoxService(GeckoDriverManager().install())
        driver = webdriver.Firefox(service=service)
        print("Firefox успешно запущен.")
        return driver
    except WebDriverException as e:
        print("Ошибка при запуске Firefox:", e)
        print(FIREFOX_INSTALL_INSTRUCTIONS)
    except Exception as e:
        print("Ошибка при установке GeckoDriver:", e)
        print(FIREFOX_DOWNLOAD_INSTRUCTIONS)
    return None

def main():
    # Проверяем драйверы обоих браузеров до запуска любого из них
    check_drivers()

    # Попытка запуска Chrome
    driver = setup_chrome()

    # Если Chrome недоступен, попробуем запустить Firefox
    if not driver:
        driver = setup_firefox()

    # Переход на сайт и завершение работы браузера
    if driver:
        try:
            driver.get(URL)
            print("Успешно открыта страница:", URL)
        finally:
            driver.quit()
            print("Браузер закрыт.")
    else:
        print("Не удалось запустить ни Chrome, ни Firefox. Проверьте установку драйверов и браузеров.")

main()
