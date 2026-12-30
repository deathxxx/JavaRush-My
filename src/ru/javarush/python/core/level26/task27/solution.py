# from selenium import webdriver
# from selenium.webdriver.common.by import By
# from selenium.webdriver.support.ui import WebDriverWait
# from selenium.common.exceptions import StaleElementReferenceException, TimeoutException

# def read_titles(driver):
#     # Здесь предполагается, что заголовки статей имеют тег h2


# def extract_titles(driver):




# def find_available_next_button(driver):
#     # Кнопка "Next" бывает ссылкой или кнопкой; на последней странице ее нет совсем
#     # или она остается на месте, но выключена (disabled, aria-disabled, класс disabled)











# def page_changed(driver, old_button, old_titles):
#     # Обычная пагинация загружает новую страницу: старая кнопка исчезает из DOM.
#     # Пагинация на JavaScript меняет список на месте: кнопка та же, а заголовки новые.








# def main():
#     # Создаем экземпляр драйвера браузера
#     driver = webdriver.Chrome()

#     try:
#         # Открытие веб-страницы
#         driver.get("http://example.com/articles")

#         # Извлечение заголовков с первой страницы



#         # Цикл идет, пока на странице есть доступная кнопка "Next"





#             # Переход на следующую страницу и ожидание, пока на странице появятся новые статьи



#                 # Страница не сменилась: в начале цикла снова проверяем кнопку "Next"
#                 # и, если она по-прежнему доступна, кликаем еще раз



#             # Извлечение заголовков с новой страницы


#     finally:
#         # Закрытие драйвера
#         driver.quit()

# main()



#_____________________________
from selenium import webdriver
from selenium.webdriver.common.by import By
from selenium.webdriver.support.ui import WebDriverWait
from selenium.common.exceptions import StaleElementReferenceException, TimeoutException

def read_titles(driver):
    # Здесь предполагается, что заголовки статей имеют тег h2
    return [title.text for title in driver.find_elements(By.TAG_NAME, "h2")]

def extract_titles(driver):
    titles = read_titles(driver)
    for title in titles:
        print(title)
    return titles

def find_available_next_button(driver):
    # Кнопка "Next" бывает ссылкой или кнопкой; на последней странице ее нет совсем
    # или она остается на месте, но выключена (disabled, aria-disabled, класс disabled)
    candidates = driver.find_elements(
        By.XPATH, "//a[normalize-space()='Next'] | //button[normalize-space()='Next']"
    )
    for button in candidates:
        disabled = (
            not button.is_enabled()
            or button.get_attribute("aria-disabled") == "true"
            or "disabled" in (button.get_attribute("class") or "").split()
            or (button.tag_name == "a" and not button.get_attribute("href"))
        )
        if button.is_displayed() and not disabled:
            return button
    return None

def page_changed(driver, old_button, old_titles):
    # Обычная пагинация загружает новую страницу: старая кнопка исчезает из DOM.
    # Пагинация на JavaScript меняет список на месте: кнопка та же, а заголовки новые.
    try:
        old_button.is_enabled()
    except StaleElementReferenceException:
        return True
    try:
        return read_titles(driver) != old_titles
    except StaleElementReferenceException:
        return False  # список как раз перерисовывается, проверим еще раз

def main():
    # Создаем экземпляр драйвера браузера
    driver = webdriver.Chrome()

    try:
        # Открытие веб-страницы
        driver.get("http://example.com/articles")

        # Извлечение заголовков с первой страницы
        titles = extract_titles(driver)

        # Цикл идет, пока на странице есть доступная кнопка "Next"
        while True:
            next_button = find_available_next_button(driver)
            if next_button is None:
                print("Кнопка \"Next\" недоступна: достигнута последняя страница.")
                break

            # Переход на следующую страницу и ожидание, пока на странице появятся новые статьи
            next_button.click()
            try:
                WebDriverWait(driver, 10).until(lambda d: page_changed(d, next_button, titles))
            except TimeoutException:
                # Страница не сменилась: в начале цикла снова проверяем кнопку "Next"
                # и, если она по-прежнему доступна, кликаем еще раз
                print("Следующая страница пока не загрузилась, повторяем переход.")
                continue

            # Извлечение заголовков с новой страницы
            titles = extract_titles(driver)
    finally:
        # Закрытие драйвера
        driver.quit()

main()
