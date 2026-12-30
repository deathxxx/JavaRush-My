import pandas as pd

# Данные о продуктах
products_data = {
    "наименование": ["Товар A", "Товар B", "Товар C"],
    "цена": [23.5, 45.2, 12.0],
    "количество на складе": [10, 5, 20]
}

# Создание DataFrame


# Запись DataFrame в Excel с автоматической установкой ширины столбцов





#_____________________________
import pandas as pd

# Данные о продуктах
products_data = {
    "наименование": ["Товар A", "Товар B", "Товар C"],
    "цена": [23.5, 45.2, 12.0],
    "количество на складе": [10, 5, 20]
}

# Создание DataFrame
df = pd.DataFrame(products_data)

# Запись DataFrame в Excel с автоматической установкой ширины столбцов
with pd.ExcelWriter('products.xlsx', engine='xlsxwriter') as writer:
    df.to_excel(writer, index=False, sheet_name='Sheet1')
    worksheet = writer.sheets['Sheet1']
    
    # Установка ширины столбцов в соответствии с содержимым данных
    for column in df:
        max_len = max(
            df[column].astype(str).map(len).max(),  # длина самого длинного значения в столбце
            len(column)  # длина заголовка столбца
        )
        col_idx = df.columns.get_loc(column)  # индекс текущего столбца
        worksheet.set_column(col_idx, col_idx, max_len + 2)  # установка ширины столбца
