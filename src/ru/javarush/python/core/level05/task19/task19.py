# Просто и сложно одновременно

# Создай 5 кортежей с разной длинной: 0 элементов, 1 элемент, 5 элементов, 100 элементов, 1000 элементов.
# Выведи их на экран.

# Напишите тут ваш код
#__________________________________
# Пустой кортеж
tuple_0 = ()

# Кортеж с 1 элементом
tuple_1 = (1,)

# Кортеж с 5 элементами
tuple_5 = (1, 2, 3, 4, 5)

# Кортеж со 100 элементами
tuple_100 = tuple(range(100))

# Кортеж с 1000 элементами
tuple_1000 = tuple(range(1000))

# Вывод кортежей на экран
print("Tuple with 0 elements:", tuple_0)
print("Tuple with 1 element:", tuple_1)
print("Tuple with 5 elements:", tuple_5)
print("Tuple with 100 elements:", tuple_100)
print("Tuple with 1000 elements:", tuple_1000)