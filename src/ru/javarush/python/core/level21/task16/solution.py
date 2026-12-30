import pandas as pd
from random import randint

# Генерация тестовых данных для температуры и влажности
def generate_data():
    return {
        'day': ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
        'temperature_source_1': [randint(20, 30) for _ in range(7)],
        'humidity_source_1': [randint(50, 70) for _ in range(7)],
        'temperature_source_2': [randint(20, 30) for _ in range(7)],
        'humidity_source_2': [randint(50, 70) for _ in range(7)]
    }

# Объединение данных


# Запись DataFrame в Excel с отдельными листами по дням



#_____________________________
import pandas as pd
from random import randint

# Генерация тестовых данных для температуры и влажности
def generate_data():
    return {
        'day': ['Monday', 'Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday'],
        'temperature_source_1': [randint(20, 30) for _ in range(7)],
        'humidity_source_1': [randint(50, 70) for _ in range(7)],
        'temperature_source_2': [randint(20, 30) for _ in range(7)],
        'humidity_source_2': [randint(50, 70) for _ in range(7)]
    }

# Объединение данных
def combine_data():
    data = generate_data()
    df = pd.DataFrame(data)
    return df

# Запись DataFrame в Excel с отдельными листами по дням
def write_to_excel(df):
    with pd.ExcelWriter('climate_reports.xlsx') as writer:
        for day in df['day']:
            day_data = df[df['day'] == day]
            day_data.to_excel(writer, sheet_name=day, index=False)

# Основной код
df = combine_data()
write_to_excel(df)
