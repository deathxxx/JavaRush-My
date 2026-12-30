# from datetime import datetime

# # Извлечение текущей даты


# # Форматирование даты в строку "ГГГГ-ММ-ДД"


# # Вывод на экран



#_____________________________
from datetime import datetime

# Извлечение текущей даты
current_date = datetime.now()

# Форматирование даты в строку "ГГГГ-ММ-ДД"
formatted_date = current_date.strftime("%Y-%m-%d")

# Вывод на экран
print(formatted_date)
