# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Страница лежит рядом со скриптом: index.html с элементом, у которого id="header"
# page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Открытие веб-страницы
#     driver.get(page_url)

#     # Поиск элемента по уникальному идентификатору 'header'


#     # Извлечение и вывод текста элемента


# finally:
#     # Завершение сеанса браузера — даже если по ходу возникла ошибка
#     pass



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By

# Страница лежит рядом со скриптом: index.html с элементом, у которого id="header"
page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открытие веб-страницы
    driver.get(page_url)

    # Поиск элемента по уникальному идентификатору 'header'
    header_element = driver.find_element(By.ID, 'header')

    # Извлечение и вывод текста элемента
    print(header_element.text)
finally:
    # Завершение сеанса браузера — даже если по ходу возникла ошибка
    driver.quit()
