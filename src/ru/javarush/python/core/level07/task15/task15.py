# Заморозка

# Напишите программу, которая создает несколько объектов типа frozenset из различных итерируемых объектов (список, строка).
# Программа должна:
# Создать frozenset из списка.
# Создать frozenset из строки.
# Выполнить объединение, пересечение, разность и симметрическую разность двух frozenset множеств.
# Вывести результаты каждой операции.

# Напишите тут ваш код
#___________________________
# Создаем frozenset из списка
list_frozen = frozenset([1, 2, 3, 4, 5])

# Создаем frozenset из строки
string_frozen = frozenset("abcde")

# Объединение
union_result = list_frozen | string_frozen

# Пересечение
intersection_result = list_frozen & string_frozen

# Разность
difference_result = list_frozen - string_frozen

# Симметрическая разность
symmetric_difference_result = list_frozen ^ string_frozen

# Вывод результатов
print(f"Объединение: {union_result}")
print(f"Пересечение: {intersection_result}")
print(f"Разность: {difference_result}")
print(f"Симметрическая разность: {symmetric_difference_result}")