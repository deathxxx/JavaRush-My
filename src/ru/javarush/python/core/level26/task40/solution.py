# import unittest
# from selenium import webdriver
# from selenium.common.exceptions import StaleElementReferenceException, TimeoutException, WebDriverException
# from selenium.webdriver.common.by import By
# from selenium.webdriver.chrome.options import Options as ChromeOptions
# from selenium.webdriver.chrome.service import Service as ChromeService
# from selenium.webdriver.firefox.options import Options as FirefoxOptions
# from selenium.webdriver.firefox.service import Service as FirefoxService
# from selenium.webdriver.support import expected_conditions as EC
# from selenium.webdriver.support.ui import WebDriverWait
# from webdriver_manager.chrome import ChromeDriverManager
# from webdriver_manager.firefox import GeckoDriverManager

# # Учебный сайт для тренировки автотестов: на нем есть страницы входа и регистрации
# BASE_URL = "https://practice.expandtesting.com"

# PAGE_LOAD_TIMEOUT = 30  # Сколько секунд ждать загрузки страницы
# ELEMENT_TIMEOUT = 15  # Сколько секунд ждать появления элемента


# class TestWebElements(unittest.TestCase):

#     # Параметры для тестирования: страница, проверяемый элемент и его локаторы.
#     # У каждого элемента несколько локаторов: если в интерфейсе поменяется один
#     # из них (например, id), элемент найдется по следующему
#     test_cases = [
#         ("/login", "кнопка «Вход»", [
#             (By.ID, "submit-login"),
#             (By.CSS_SELECTOR, "form#login button[type='submit']"),
#             (By.XPATH, "//form[@action='/authenticate']//button[@type='submit']"),
#         ]),
#         ("/login", "поле «Имя пользователя»", [
#             (By.ID, "username"),
#             (By.NAME, "username"),
#         ]),
#         ("/register", "форма «Регистрация»", [
#             (By.ID, "register"),
#             (By.CSS_SELECTOR, "form[data-testid='register']"),
#             (By.CSS_SELECTOR, "form[action='/register']"),
#         ]),
#         ("/register", "поле «Подтверждение пароля»", [
#             (By.ID, "confirmPassword"),
#             (By.NAME, "confirmPassword"),
#         ]),
#     ]

#     browser_names = ["chrome", "firefox"]

#     def setUp(self):
#         """Инициализация браузеров для каждого теста"""
#         self.browsers = {}
#         self.start_errors = {}
#         for name in self.browser_names:
#             try:
#                 browser = self.start_browser(name)
#             except Exception as e:  # браузер не установлен или драйвер не удалось скачать
#                 self.start_errors[name] = e
#                 continue
#             browser.set_page_load_timeout(PAGE_LOAD_TIMEOUT)
#             self.browsers[name] = browser

#     def tearDown(self):
#         """Закрытие браузеров после каждого теста"""
#         for browser in self.browsers.values():
#             browser.quit()

#     def start_browser(self, name):
#         """Запускает браузер. Стратегия загрузки eager: не ждать картинок, рекламы и
#         сторонних скриптов — нужные элементы дождется явное ожидание."""
#         if name == "chrome":
#             options = ChromeOptions()
#             options.page_load_strategy = "eager"
#             return webdriver.Chrome(service=ChromeService(ChromeDriverManager().install()), options=options)
#         options = FirefoxOptions()
#         options.page_load_strategy = "eager"
#         return webdriver.Firefox(service=FirefoxService(GeckoDriverManager().install()), options=options)

#     def open_page(self, browser, url, attempts=2):
#         """Открывает страницу; при тайм-ауте или сетевой ошибке пробует еще раз."""
#         for attempt in range(1, attempts + 1):
#             try:
#                 browser.get(url)
#                 return
#             except (TimeoutException, WebDriverException):
#                 if attempt == attempts:
#                     raise

#     def wait_for_element(self, browser, locators, timeout=ELEMENT_TIMEOUT):
#         """Явное ожидание: ждет, пока элемент станет видимым хотя бы по одному из локаторов.
#         Возвращает элемент или None, если за отведенное время он не появился.
#         Если скрипт страницы перерисует элемент, ожидание не падает, а ищет его заново."""
#         wait = WebDriverWait(browser, timeout, ignored_exceptions=(StaleElementReferenceException,))
#         try:
#             return wait.until(EC.any_of(*(EC.visibility_of_element_located(locator) for locator in locators)))
#         except TimeoutException:
#             return None

#     def test_elements_on_different_pages(self):
#         """Основной тест с параметризацией для проверки элементов на страницах в разных браузерах."""







# # Запуск тестов
# unittest.main()



#_____________________________
import unittest
from selenium import webdriver
from selenium.common.exceptions import StaleElementReferenceException, TimeoutException, WebDriverException
from selenium.webdriver.common.by import By
from selenium.webdriver.chrome.options import Options as ChromeOptions
from selenium.webdriver.chrome.service import Service as ChromeService
from selenium.webdriver.firefox.options import Options as FirefoxOptions
from selenium.webdriver.firefox.service import Service as FirefoxService
from selenium.webdriver.support import expected_conditions as EC
from selenium.webdriver.support.ui import WebDriverWait
from webdriver_manager.chrome import ChromeDriverManager
from webdriver_manager.firefox import GeckoDriverManager

# Учебный сайт для тренировки автотестов: на нем есть страницы входа и регистрации
BASE_URL = "https://practice.expandtesting.com"

PAGE_LOAD_TIMEOUT = 30  # Сколько секунд ждать загрузки страницы
ELEMENT_TIMEOUT = 15  # Сколько секунд ждать появления элемента


class TestWebElements(unittest.TestCase):

    # Параметры для тестирования: страница, проверяемый элемент и его локаторы.
    # У каждого элемента несколько локаторов: если в интерфейсе поменяется один
    # из них (например, id), элемент найдется по следующему
    test_cases = [
        ("/login", "кнопка «Вход»", [
            (By.ID, "submit-login"),
            (By.CSS_SELECTOR, "form#login button[type='submit']"),
            (By.XPATH, "//form[@action='/authenticate']//button[@type='submit']"),
        ]),
        ("/login", "поле «Имя пользователя»", [
            (By.ID, "username"),
            (By.NAME, "username"),
        ]),
        ("/register", "форма «Регистрация»", [
            (By.ID, "register"),
            (By.CSS_SELECTOR, "form[data-testid='register']"),
            (By.CSS_SELECTOR, "form[action='/register']"),
        ]),
        ("/register", "поле «Подтверждение пароля»", [
            (By.ID, "confirmPassword"),
            (By.NAME, "confirmPassword"),
        ]),
    ]

    browser_names = ["chrome", "firefox"]

    def setUp(self):
        """Инициализация браузеров для каждого теста"""
        self.browsers = {}
        self.start_errors = {}
        for name in self.browser_names:
            try:
                browser = self.start_browser(name)
            except Exception as e:  # браузер не установлен или драйвер не удалось скачать
                self.start_errors[name] = e
                continue
            browser.set_page_load_timeout(PAGE_LOAD_TIMEOUT)
            self.browsers[name] = browser

    def tearDown(self):
        """Закрытие браузеров после каждого теста"""
        for browser in self.browsers.values():
            browser.quit()

    def start_browser(self, name):
        """Запускает браузер. Стратегия загрузки eager: не ждать картинок, рекламы и
        сторонних скриптов — нужные элементы дождется явное ожидание."""
        if name == "chrome":
            options = ChromeOptions()
            options.page_load_strategy = "eager"
            return webdriver.Chrome(service=ChromeService(ChromeDriverManager().install()), options=options)
        options = FirefoxOptions()
        options.page_load_strategy = "eager"
        return webdriver.Firefox(service=FirefoxService(GeckoDriverManager().install()), options=options)

    def open_page(self, browser, url, attempts=2):
        """Открывает страницу; при тайм-ауте или сетевой ошибке пробует еще раз."""
        for attempt in range(1, attempts + 1):
            try:
                browser.get(url)
                return
            except (TimeoutException, WebDriverException):
                if attempt == attempts:
                    raise

    def wait_for_element(self, browser, locators, timeout=ELEMENT_TIMEOUT):
        """Явное ожидание: ждет, пока элемент станет видимым хотя бы по одному из локаторов.
        Возвращает элемент или None, если за отведенное время он не появился.
        Если скрипт страницы перерисует элемент, ожидание не падает, а ищет его заново."""
        wait = WebDriverWait(browser, timeout, ignored_exceptions=(StaleElementReferenceException,))
        try:
            return wait.until(EC.any_of(*(EC.visibility_of_element_located(locator) for locator in locators)))
        except TimeoutException:
            return None

    def test_elements_on_different_pages(self):
        """Основной тест с параметризацией для проверки элементов на страницах в разных браузерах."""
        for browser_name in self.browser_names:
            for path, element_name, locators in self.test_cases:
                with self.subTest(browser=browser_name, page=path, element=element_name):
                    browser = self.browsers.get(browser_name)
                    if browser is None:
                        self.skipTest(f"браузер {browser_name} не запустился: {self.start_errors[browser_name]}")
                    self.open_page(browser, BASE_URL + path)  # Открываем страницу
                    element = self.wait_for_element(browser, locators)
                    # Проверяем, что элемент найден и виден
                    self.assertIsNotNone(
                        element,
                        f"Не найден элемент: {element_name}, страница {path}, браузер {browser_name}"
                    )

# Запуск тестов
unittest.main()
