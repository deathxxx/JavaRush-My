import pandas as pd
from pandas import ExcelWriter

# Данные о студенческих результатах
data = {
    'имя студента': ['Алексей', 'Мария', 'Иван', 'Ольга', 'Светлана'],
    'предмет': ['Математика', 'Физика', 'Химия', 'Литература', 'Биология'],
    'оценка': [5, 4, 3, 5, 4]
}

# Создание DataFrame


# Подсчет необходимой статистики


# Создание дополнительного листа 'Summary'


# Экспорт в Excel



#_____________________________
import pandas as pd
from pandas import ExcelWriter

# Данные о студенческих результатах
data = {
    'имя студента': ['Алексей', 'Мария', 'Иван', 'Ольга', 'Светлана'],
    'предмет': ['Математика', 'Физика', 'Химия', 'Литература', 'Биология'],
    'оценка': [5, 4, 3, 5, 4]
}

# Создание DataFrame
df = pd.DataFrame(data)

# Подсчет необходимой статистики
total_students = df['имя студента'].nunique()
average_grade = df['оценка'].mean()
unique_subjects = df['предмет'].nunique()

# Создание дополнительного листа 'Summary'
summary_data = {
    'Общее количество студентов': [total_students],
    'Средняя оценка': [average_grade],
    'Количество предметов': [unique_subjects]
}

summary_df = pd.DataFrame(summary_data)

# Экспорт в Excel
with ExcelWriter('student_report.xlsx') as writer:
    df.to_excel(writer, sheet_name='Students', index=False)
    summary_df.to_excel(writer, sheet_name='Summary', index=False)

    # Автоматическая установка ширины столбцов
    for sheet_name in writer.sheets:
        worksheet = writer.sheets[sheet_name]
        for column in worksheet.columns:
            max_length = 0
            column = [cell for cell in column]
            for cell in column:
                try:
                    if len(str(cell.value)) > max_length:
                        max_length = len(cell.value)
                except:
                    pass
            adjusted_width = (max_length + 2)
            worksheet.column_dimensions[column[0].column_letter].width = adjusted_width
