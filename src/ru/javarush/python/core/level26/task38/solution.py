# import unittest

# def add_item(lst, item):
#     """Добавляет элемент в список."""
#     lst.append(item)

# def remove_item(lst, item):
#     """Удаляет элемент из списка."""
#     lst.remove(item)

# class TestListOperations(unittest.TestCase):
#     def test_add_and_remove_item(self):
#         # Создаем пустой список

        
#         # Добавляем элемент

        
#         # Проверяем, что элемент был добавлен

        
#         # Удаляем элемент

        
#         # Проверяем, что список снова пустой


# unittest.main()


#_____________________________
import unittest

def add_item(lst, item):
    """Добавляет элемент в список."""
    lst.append(item)

def remove_item(lst, item):
    """Удаляет элемент из списка."""
    lst.remove(item)

class TestListOperations(unittest.TestCase):
    def test_add_and_remove_item(self):
        # Создаем пустой список
        test_list = []
        
        # Добавляем элемент
        add_item(test_list, 'test_item')
        
        # Проверяем, что элемент был добавлен
        self.assertIn('test_item', test_list)
        
        # Удаляем элемент
        remove_item(test_list, 'test_item')
        
        # Проверяем, что список снова пустой
        self.assertEqual(test_list, [])

unittest.main()
