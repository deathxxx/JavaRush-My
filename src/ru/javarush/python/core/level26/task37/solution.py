# import unittest

# # Функция которую тестируем
# def string_length(s):
#     """Возвращает длину переданной строки."""
#     return len(s)


# # Класс для тестирования методов работы со строками
# class TestStringMethods(unittest.TestCase):
#     # Тест для функции string_length
#     def test_string_length(self):
#         # Проверяем, что длина строки "Hello, World!" равна 13


# # Запуск тестов
# unittest.main()



#_____________________________
import unittest

# Функция которую тестируем
def string_length(s):
    """Возвращает длину переданной строки."""
    return len(s)


# Класс для тестирования методов работы со строками
class TestStringMethods(unittest.TestCase):
    # Тест для функции string_length
    def test_string_length(self):
        # Проверяем, что длина строки "Hello, World!" равна 13
        self.assertEqual(string_length("Hello, World!"), 13)

# Запуск тестов
unittest.main()
