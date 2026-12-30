import pandas as pd

# Чтение данных из всех листов Excel-файла


# Объединение данных из всех листов в один DataFrame


# Вывод объединенного DataFrame на экран



#_____________________________
import pandas as pd

# Чтение данных из всех листов Excel-файла
file_path = 'sales_data.xlsx'  # Укажите путь к вашему Excel-файлу
all_sheets_data = pd.read_excel(file_path, sheet_name=None)

# Объединение данных из всех листов в один DataFrame
combined_data = pd.concat(all_sheets_data.values(), ignore_index=True)

# Вывод объединенного DataFrame на экран
print(combined_data)
