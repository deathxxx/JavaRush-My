# def calculate_and_report(input_file, output_file):
    # Открываем входной файл для чтения


    # Вычисляем сумму чисел в списке numbers

    # Вычисляем среднее значение; если список пустой, устанавливаем среднее равным 0


    # Открываем выходной файл для записи отчета


# Запускаем функцию с заданными именами входного и выходного файлов
# calculate_and_report('data.txt', 'report.txt')



#_____________________________
def calculate_and_report(input_file, output_file):
    # Открываем входной файл для чтения
    with open(input_file, 'r', encoding='utf-8') as file:
        numbers = []
        # Читаем каждую строку файла и отбрасываем лишние пробелы
        for line in file:
            text = line.strip()
            if not text:
                continue
            # Преобразуем строку в число: целое — в int, дробное или с экспонентой — в float.
            # Отрицательные числа тоже подходят; строку, которая не является числом, пропускаем
            try:
                number = int(text)
            except ValueError:
                try:
                    number = float(text)
                except ValueError:
                    continue
            numbers.append(number)

    # Вычисляем сумму чисел в списке numbers
    total_sum = sum(numbers)
    # Вычисляем среднее значение; если список пустой, устанавливаем среднее равным 0
    average = total_sum / len(numbers) if numbers else 0

    # Открываем выходной файл для записи отчета
    with open(output_file, 'w', encoding='utf-8') as report:
        # Записываем в файл строку с суммой и средним значением
        report.write(f"Сумма: {total_sum}, Среднее: {average}")

# Запускаем функцию с заданными именами входного и выходного файлов
calculate_and_report('data.txt', 'report.txt')
