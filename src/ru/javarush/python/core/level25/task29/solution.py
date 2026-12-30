# from selenium import webdriver
# from selenium.common.exceptions import NoSuchElementException, WebDriverException
# from selenium.webdriver.common.by import By

# # Запрашиваем у пользователя URL веб-страницы
# url = input("Введите URL веб-страницы: ").strip()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Открытие страницы по указанному URL
#     driver.get(url)

#     # Ищем первый элемент h1 и выводим его текст


# except NoSuchElementException:
#     pass

# except WebDriverException as e:
#     pass

# finally:
#     # Закрываем браузер
#     pass



#_____________________________
from selenium import webdriver
from selenium.common.exceptions import NoSuchElementException, WebDriverException
from selenium.webdriver.common.by import By

# Запрашиваем у пользователя URL веб-страницы
url = input("Введите URL веб-страницы: ").strip()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открытие страницы по указанному URL
    driver.get(url)

    # Ищем первый элемент h1 и выводим его текст
    h1_element = driver.find_element(By.TAG_NAME, 'h1')
    print(h1_element.text)

except NoSuchElementException:
    print("На странице нет элемента h1")

except WebDriverException as e:
    print("Не удалось открыть страницу:", e.msg)

finally:
    # Закрываем браузер
    driver.quit()
