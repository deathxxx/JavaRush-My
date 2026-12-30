import pandas as pd

# Чтение данных из Excel-файла "students.xlsx"


# Вывод первых пяти строк данных в виде DataFrame



#_____________________________
import pandas as pd

# Чтение данных из Excel-файла "students.xlsx"
df = pd.read_excel("students.xlsx")

# Вывод первых пяти строк данных в виде DataFrame
print(df.head())
