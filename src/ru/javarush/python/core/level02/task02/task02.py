# Возраст это только цифра

# Создайте переменную birth_year и присвойте ей ваш год рождения.
# Создайте переменную current_year и присвойте ей текущий год.
# Вычислите ваш возраст и сохраните его в переменную current_age. Выведите ее на экран.

# Напишите тут ваш код

import datetime

birth_year = 1990  # Замените 1990 на ваш реальный год рождения
current_year = datetime.date.today().year  # Текущий год берём из системной даты
current_age = current_year - birth_year
print("Ваш возраст:", current_age)