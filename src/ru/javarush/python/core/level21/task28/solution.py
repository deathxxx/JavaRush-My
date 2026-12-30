import pandas as pd
import os
from glob import glob

# Путь к директории с Excel-файлами


# Шаблон для поиска файлов


# Находим все файлы, соответствующие шаблону


# Список для хранения данных из всех файлов


# Обрабатываем каждый найденный файл


# Объединяем все DataFrame в один


# Выводим результат



#_____________________________
import pandas as pd
import os
from glob import glob

# Путь к директории с Excel-файлами
directory_path = '.'  # Файлы лежат рядом со скриптом; замените на ваш путь

# Шаблон для поиска файлов
file_pattern = os.path.join(directory_path, 'sales_data_*.xlsx')

# Находим все файлы, соответствующие шаблону
excel_files = glob(file_pattern)

# Список для хранения данных из всех файлов
dataframes = []

# Обрабатываем каждый найденный файл
for file_path in excel_files:
    # Читаем данные из текущего Excel-файла
    df = pd.read_excel(file_path)
    # Добавляем столбец с названием файла
    df['Source File'] = os.path.basename(file_path)
    # Добавляем DataFrame в список
    dataframes.append(df)

# Объединяем все DataFrame в один
combined_df = pd.concat(dataframes, ignore_index=True)

# Выводим результат
print(combined_df)
