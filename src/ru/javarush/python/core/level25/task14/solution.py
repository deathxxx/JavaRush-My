# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Страница лежит рядом со скриптом: index.html со ссылкой, у которой class="footer-link"
# page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# # Создаем экземпляр драйвера браузера
# driver = webdriver.Chrome()

# try:
#     # Открываем веб-страницу
#     driver.get(page_url)

#     # Ищем элемент-ссылку с классом 'footer-link'


#     # Извлекаем URL из элемента-ссылки


#     # Выводим URL на экран


# finally:
#     # Закрываем сеанс браузера — даже если по ходу возникла ошибка
#     pass



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By

# Страница лежит рядом со скриптом: index.html со ссылкой, у которой class="footer-link"
page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# Создаем экземпляр драйвера браузера
driver = webdriver.Chrome()

try:
    # Открываем веб-страницу
    driver.get(page_url)

    # Ищем элемент-ссылку с классом 'footer-link'
    footer_link_element = driver.find_element(By.CLASS_NAME, 'footer-link')

    # Извлекаем URL из элемента-ссылки
    footer_link_url = footer_link_element.get_attribute('href')

    # Выводим URL на экран
    print(footer_link_url)
finally:
    # Закрываем сеанс браузера — даже если по ходу возникла ошибка
    driver.quit()
