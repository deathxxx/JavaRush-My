# import pandas as pd

# Создание первого DataFrame с данными о продуктах
products_data = {
    "Наименование": ["Яблоки", "Бананы", "Апельсины"],
    "Цена": [100, 80, 90]
}


# Создание второго DataFrame с данными о покупателях
customers_data = {
    "Имя": ["Алексей", "Мария", "Иван"],
    "Возраст": [30, 25, 40]
}


# Запись обоих DataFrame в один Excel-файл



#_____________________________
import pandas as pd

# Создание первого DataFrame с данными о продуктах
products_data = {
    "Наименование": ["Яблоки", "Бананы", "Апельсины"],
    "Цена": [100, 80, 90]
}
products_df = pd.DataFrame(products_data)

# Создание второго DataFrame с данными о покупателях
customers_data = {
    "Имя": ["Алексей", "Мария", "Иван"],
    "Возраст": [30, 25, 40]
}
customers_df = pd.DataFrame(customers_data)

# Запись обоих DataFrame в один Excel-файл
with pd.ExcelWriter("market_data.xlsx") as writer:
    products_df.to_excel(writer, sheet_name='Продукты', index=False)
    customers_df.to_excel(writer, sheet_name='Покупатели', index=False)
