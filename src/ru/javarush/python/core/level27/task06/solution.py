# from datetime import datetime

# # Запрос ввода первой даты

# # Запрос ввода второй даты


# # Преобразование строк в объекты datetime


# # Вычисление разницы между датами

# # Вывод количества дней



#_____________________________
from datetime import datetime

# Запрос ввода первой даты
date_str1 = input("Введите первую дату (ГГГГ-ММ-ДД): ")
# Запрос ввода второй даты
date_str2 = input("Введите вторую дату (ГГГГ-ММ-ДД): ")

# Преобразование строк в объекты datetime
date1 = datetime.strptime(date_str1, "%Y-%m-%d")
date2 = datetime.strptime(date_str2, "%Y-%m-%d")

# Вычисление разницы между датами
delta = date2 - date1
# Вывод количества дней
print("Количество дней между датами:", abs(delta.days))
