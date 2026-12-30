import pandas as pd

# Загрузка данных из Excel
input_file = 'transactions.xlsx'
output_file = 'cleaned_transactions.xlsx'
df = pd.read_excel(input_file, engine='openpyxl')

# Первоначальное количество строк
initial_row_count = len(df)

# Удаление строк, где отсутствуют ключевые значения (например, transaction_id, customer_id, date)


# Удаление дубликатов


# Преобразование столбца с датами в формат 'yyyy-mm-dd'


# Преобразование столбца 'amount' в числовой формат с пропуском строк, которые не удается преобразовать


# Удаление строк с оставшимися пропусками после преобразований


# Подсчет количества удаленных строк


# Сохранение очищенных и отформатированных данных в новый Excel файл


# Вывод информации о количестве удаленных строк


# Вывод информации о типах данных каждого столбца после очистки



#_____________________________
import pandas as pd

# Загрузка данных из Excel
input_file = 'transactions.xlsx'
output_file = 'cleaned_transactions.xlsx'
df = pd.read_excel(input_file, engine='openpyxl')

# Первоначальное количество строк
initial_row_count = len(df)

# Удаление строк, где отсутствуют ключевые значения (например, transaction_id, customer_id, date)
df.dropna(subset=['transaction_id', 'customer_id', 'date'], inplace=True)

# Удаление дубликатов
df.drop_duplicates(inplace=True)

# Преобразование столбца с датами в формат 'yyyy-mm-dd'
if 'date' in df.columns:
    df['date'] = pd.to_datetime(df['date'], errors='coerce').dt.strftime('%Y-%m-%d')

# Преобразование столбца 'amount' в числовой формат с пропуском строк, которые не удается преобразовать
if 'amount' in df.columns:
    df['amount'] = pd.to_numeric(df['amount'], errors='coerce')

# Удаление строк с оставшимися пропусками после преобразований
df.dropna(inplace=True)

# Подсчет количества удаленных строк
cleaned_row_count = len(df)
removed_rows = initial_row_count - cleaned_row_count

# Сохранение очищенных и отформатированных данных в новый Excel файл
df.to_excel(output_file, index=False, engine='openpyxl')

# Вывод информации о количестве удаленных строк
print(f"Количество удаленных строк: {removed_rows}")

# Вывод информации о типах данных каждого столбца после очистки
print("Типы данных каждого столбца после очистки:")
print(df.dtypes)
