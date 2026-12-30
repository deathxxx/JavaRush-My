import pandas as pd

# Чтение данных из Excel-файлов


# Объединение данных по столбцу "Product" с использованием метода "inner"


# Вывод итогового DataFrame на экран



#_____________________________
import pandas as pd

# Чтение данных из Excel-файлов
sales_data = pd.read_excel('sales.xlsx')
price_data = pd.read_excel('prices.xlsx')

# Объединение данных по столбцу "Product" с использованием метода "inner"
merged_data = pd.merge(sales_data, price_data, on='Product', how='inner')

# Вывод итогового DataFrame на экран
print(merged_data)
