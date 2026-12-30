# Пересечение имен.

# Вызовите функцию sqrt вашего модуля math.
# Вызовите функцию sqrt встроенного модуля math.

# Напишите тут ваш код


#_____________________________
# Рядом с программой лежит наш math.py. Python ищет модули сначала в каталоге
# запускаемой программы, поэтому обычный import math нашёл бы наш файл,
# а не встроенный модуль. Отсюда и пересечение имен.
import os
import sys

# Каталог, в котором лежат task17.py и наш math.py
here = os.path.dirname(os.path.realpath(__file__))

# Импортируем встроенный модуль math: на время импорта убираем каталог
# программы из путей поиска, чтобы наш math.py его не заслонил
saved_path = sys.path
sys.path = [p for p in sys.path if os.path.realpath(p or os.curdir) != here]
try:
    import math as std_math
finally:
    sys.path = saved_path

# Вызов функции sqrt стандартного модуля math
print(std_math.sqrt(9))

# Импортируем пользовательский модуль math
import importlib.util

# Путь к пользовательскому модулю: math.py лежит рядом с программой
custom_math_path = os.path.join(here, "math.py")

# Загружаем пользовательский модуль math под другим именем, чтобы он не пересёкся со стандартным
spec = importlib.util.spec_from_file_location("custom_math", custom_math_path)
custom_math = importlib.util.module_from_spec(spec)
spec.loader.exec_module(custom_math)

# Вызов функции sqrt из пользовательского модуля math
custom_math.sqrt(9)
