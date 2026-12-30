import pandas as pd

# Чтение данных из двух Excel файлов


# Прочитать Excel файлы в DataFrame


# Объединение DataFrames


# Вывод объединенного DataFrame



#_____________________________
import pandas as pd

# Чтение данных из двух Excel файлов
file1 = 'data1.xlsx'
file2 = 'data2.xlsx'

# Прочитать Excel файлы в DataFrame
df1 = pd.read_excel(file1)
df2 = pd.read_excel(file2)

# Объединение DataFrames
combined_df = pd.concat([df1, df2], ignore_index=True)

# Вывод объединенного DataFrame
print(combined_df)
