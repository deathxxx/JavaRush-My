# from selenium import webdriver
# from selenium.common.exceptions import (
#     StaleElementReferenceException,
#     TimeoutException,
#     WebDriverException,
# )
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.webdriver.support import expected_conditions as EC

# # Страница, на которой цитаты добавляет JavaScript через 10 секунд после загрузки:
# # в исходном HTML блок #quotesPlaceholder пуст
# URL = 'https://quotes.toscrape.com/js-delayed/'

# # Текст первой цитаты — элемент, который появляется на странице только после работы скрипта
# ELEMENT_LOCATOR = (By.CSS_SELECTOR, '#quotesPlaceholder .quote .text')

# # Сколько секунд ждать элемент: с запасом, скрипт страницы срабатывает через 10 секунд
# WAIT_SECONDS = 20

# # Инициализация веб-драйвера, например, для Chrome
# driver = webdriver.Chrome()

# try:
#     # Открытие страницы динамического веб-сайта
#     driver.set_page_load_timeout(30)
#     driver.get(URL)

#     # Явное ожидание. Если скрипт перерисует блок и найденный элемент устареет,
#     # ожидание не падает, а ищет элемент заново
#     wait = WebDriverWait(driver, WAIT_SECONDS, ignored_exceptions=(StaleElementReferenceException,))

#     # Ждем, пока элемент появится на странице и станет видимым
#     wait.until(EC.visibility_of_element_located(ELEMENT_LOCATOR))

#     # Ждем, пока у элемента появится непустой текст, и извлекаем его
#     text_content = wait.until(lambda d: d.find_element(*ELEMENT_LOCATOR).text.strip())

#     # Вывод извлеченного текста на экран
#     print("Текстовое содержимое элемента:", text_content)

# except TimeoutException:
#     print(f"Элемент не загрузился за {WAIT_SECONDS} секунд: страница не ответила или скрипт не добавил содержимое")

# except WebDriverException as e:
#     print("Не удалось открыть страницу:", e.msg)

# finally:
#     # Закрытие веб-драйвера
#     driver.quit()


# # Это демонстрационный пример.
# # Примерно так будет выглядеть код работы с Selenium
# # Просто сдайте его на проверку.


#_____________________________
from selenium import webdriver
from selenium.common.exceptions import (
    StaleElementReferenceException,
    TimeoutException,
    WebDriverException,
)
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.webdriver.support import expected_conditions as EC

# Страница, на которой цитаты добавляет JavaScript через 10 секунд после загрузки:
# в исходном HTML блок #quotesPlaceholder пуст
URL = 'https://quotes.toscrape.com/js-delayed/'

# Текст первой цитаты — элемент, который появляется на странице только после работы скрипта
ELEMENT_LOCATOR = (By.CSS_SELECTOR, '#quotesPlaceholder .quote .text')

# Сколько секунд ждать элемент: с запасом, скрипт страницы срабатывает через 10 секунд
WAIT_SECONDS = 20

# Инициализация веб-драйвера, например, для Chrome
driver = webdriver.Chrome()

try:
    # Открытие страницы динамического веб-сайта
    driver.set_page_load_timeout(30)
    driver.get(URL)

    # Явное ожидание. Если скрипт перерисует блок и найденный элемент устареет,
    # ожидание не падает, а ищет элемент заново
    wait = WebDriverWait(driver, WAIT_SECONDS, ignored_exceptions=(StaleElementReferenceException,))

    # Ждем, пока элемент появится на странице и станет видимым
    wait.until(EC.visibility_of_element_located(ELEMENT_LOCATOR))

    # Ждем, пока у элемента появится непустой текст, и извлекаем его
    text_content = wait.until(lambda d: d.find_element(*ELEMENT_LOCATOR).text.strip())

    # Вывод извлеченного текста на экран
    print("Текстовое содержимое элемента:", text_content)

except TimeoutException:
    print(f"Элемент не загрузился за {WAIT_SECONDS} секунд: страница не ответила или скрипт не добавил содержимое")

except WebDriverException as e:
    print("Не удалось открыть страницу:", e.msg)

finally:
    # Закрытие веб-драйвера
    driver.quit()
