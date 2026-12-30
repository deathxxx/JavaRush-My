# from selenium import webdriver
# from selenium.common.exceptions import NoSuchElementException, TimeoutException
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait

# # Создаем экземпляр драйвера браузера
# with webdriver.Chrome() as driver:
#     # Открытие начальной страницы (замените URL на нужный)
#     driver.get("URL_OF_THE_PAGE")

#     while True:
#         # Ожидание появления элементов с классом "title_class" и получение заголовков
#         try:


#             # Вывод текста каждого найденного заголовка


#         except TimeoutException:
#             # Если за 10 секунд элементы так и не появились, вывести сообщение
#             print("Заголовки на этой странице не найдены.")

#         # Поиск кнопки "Далее" (ссылки или кнопки) для перехода на следующую страницу
#         try:


#         except NoSuchElementException:
#             # Если кнопки "Далее" на странице нет, завершить выполнение
#             print("Кнопка 'Далее' не найдена. Завершение.")
#             break

#         # Кнопка есть, но скрыта или неактивна: дальше страниц нет, завершить выполнение


#         # Нажатие на кнопку "Далее"


#         # Ожидание загрузки следующей страницы: старая кнопка исчезает вместе со старой страницей




#_____________________________
from selenium import webdriver
from selenium.common.exceptions import NoSuchElementException, TimeoutException
from selenium.webdriver.common.by import By
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait

# Создаем экземпляр драйвера браузера
with webdriver.Chrome() as driver:
    # Открытие начальной страницы (замените URL на нужный)
    driver.get("URL_OF_THE_PAGE")

    while True:
        # Ожидание появления элементов с классом "title_class" и получение заголовков
        try:
            WebDriverWait(driver, 10).until(
                EC.presence_of_element_located((By.CLASS_NAME, "title_class"))
            )
            titles = driver.find_elements(By.CLASS_NAME, "title_class")

            # Вывод текста каждого найденного заголовка
            for title in titles:
                print(title.text)

        except TimeoutException:
            # Если за 10 секунд элементы так и не появились, вывести сообщение
            print("Заголовки на этой странице не найдены.")

        # Поиск кнопки "Далее" (ссылки или кнопки) для перехода на следующую страницу
        try:
            next_button = driver.find_element(
                By.XPATH, "//*[self::a or self::button][normalize-space()='Далее']"
            )
        except NoSuchElementException:
            # Если кнопки "Далее" на странице нет, завершить выполнение
            print("Кнопка 'Далее' не найдена. Завершение.")
            break

        # Кнопка есть, но скрыта или неактивна: дальше страниц нет, завершить выполнение
        if not (next_button.is_displayed() and next_button.is_enabled()):
            print("Кнопка 'Далее' недоступна. Завершение.")
            break

        # Нажатие на кнопку "Далее"
        next_button.click()

        # Ожидание загрузки следующей страницы: старая кнопка исчезает вместе со старой страницей
        try:
            WebDriverWait(driver, 10).until(EC.staleness_of(next_button))
        except TimeoutException:
            print("Следующая страница не загрузилась. Завершение.")
            break
