# from pathlib import Path

# from selenium import webdriver
# from selenium.webdriver.common.by import By

# # Страница лежит рядом со скриптом: index.html с таблицей, строки которой помечены классом `data-row`
# page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

# driver = webdriver.Chrome()

# try:
#     # Открытие указанной веб-страницы
#     driver.get(page_url)

#     # Поиск таблицы на странице


#     # Поиск внутри таблицы всех строк с классом `data-row`


#     # Извлечение и вывод значений из ячеек с классом `data-value` для каждой строки


# finally:
#     # Корректное завершение сеанса — даже если по ходу возникла ошибка
#     pass



#_____________________________
from pathlib import Path

from selenium import webdriver
from selenium.webdriver.common.by import By

# Страница лежит рядом со скриптом: index.html с таблицей, строки которой помечены классом `data-row`
page_url = (Path(__file__).resolve().parent / "index.html").as_uri()

driver = webdriver.Chrome()

try:
    # Открытие указанной веб-страницы
    driver.get(page_url)

    # Поиск таблицы на странице
    table = driver.find_element(By.TAG_NAME, "table")

    # Поиск внутри таблицы всех строк с классом `data-row`
    rows = table.find_elements(By.CSS_SELECTOR, "tr.data-row")

    # Извлечение и вывод значений из ячеек с классом `data-value` для каждой строки
    for row in rows:
        value_element = row.find_element(By.CSS_SELECTOR, "td.data-value")
        print(value_element.text)
finally:
    # Корректное завершение сеанса — даже если по ходу возникла ошибка
    driver.quit()
