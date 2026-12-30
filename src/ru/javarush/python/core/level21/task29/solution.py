import pandas as pd

# Создаем DataFrame с 5 строками, включая пропуски и дубликаты
data = {
    'Name': ['Alice', 'Bob', 'Charlie', 'David', 'Bob'],
    'Age': [25, 30, None, 45, 30],
    'Department': ['HR', 'IT', 'Finance', None, 'IT']
}



# Удаляем строки с пустыми значениями


# Удаляем дубликаты


# Выводим очищенный DataFrame



#_____________________________
import pandas as pd

# Создаем DataFrame с 5 строками, включая пропуски и дубликаты
data = {
    'Name': ['Alice', 'Bob', 'Charlie', 'David', 'Bob'],
    'Age': [25, 30, None, 45, 30],
    'Department': ['HR', 'IT', 'Finance', None, 'IT']
}

df = pd.DataFrame(data)

# Удаляем строки с пустыми значениями
df = df.dropna()

# Удаляем дубликаты
df = df.drop_duplicates()

# Выводим очищенный DataFrame
print(df)
