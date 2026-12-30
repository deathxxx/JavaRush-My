import pandas as pd

# Создаем данные для каждого квартала
data_first_quarter = {
    "Товар": ["Товар A", "Товар B", "Товар C"],
    "Количество": [100, 150, 200],
    "Прибыль": [1000, 1500, 2000]
}

data_second_quarter = {
    "Товар": ["Товар D", "Товар E", "Товар F"],
    "Количество": [110, 160, 210],
    "Прибыль": [1100, 1600, 2100]
}

data_third_quarter = {
    "Товар": ["Товар G", "Товар H", "Товар I"],
    "Количество": [120, 170, 220],
    "Прибыль": [1200, 1700, 2200]
}

# Создаем DataFrame для каждого квартала


# Пишем DataFrame в Excel файл на разные листы



#_____________________________
import pandas as pd

# Создаем данные для каждого квартала
data_first_quarter = {
    "Товар": ["Товар A", "Товар B", "Товар C"],
    "Количество": [100, 150, 200],
    "Прибыль": [1000, 1500, 2000]
}

data_second_quarter = {
    "Товар": ["Товар D", "Товар E", "Товар F"],
    "Количество": [110, 160, 210],
    "Прибыль": [1100, 1600, 2100]
}

data_third_quarter = {
    "Товар": ["Товар G", "Товар H", "Товар I"],
    "Количество": [120, 170, 220],
    "Прибыль": [1200, 1700, 2200]
}

# Создаем DataFrame для каждого квартала
df_first_quarter = pd.DataFrame(data_first_quarter)
df_second_quarter = pd.DataFrame(data_second_quarter)
df_third_quarter = pd.DataFrame(data_third_quarter)

# Пишем DataFrame в Excel файл на разные листы
with pd.ExcelWriter('quarterly_sales.xlsx') as writer:
    df_first_quarter.to_excel(writer, sheet_name='Первый квартал', index=False)
    df_second_quarter.to_excel(writer, sheet_name='Второй квартал', index=False)
    df_third_quarter.to_excel(writer, sheet_name='Третий квартал', index=False)
