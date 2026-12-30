import pandas as pd

# Чтение данных с листа "Q1" в файле "sales_data.xlsx"


# Вывод первых десяти строк DataFrame на экран



#_____________________________
import pandas as pd

# Чтение данных с листа "Q1" в файле "sales_data.xlsx"
df = pd.read_excel("sales_data.xlsx", sheet_name="Q1")

# Вывод первых десяти строк DataFrame на экран
print(df.head(10))
