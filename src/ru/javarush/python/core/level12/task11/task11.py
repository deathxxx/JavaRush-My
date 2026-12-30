# Копирование файла

# Напишите программу, которая копирует файл source.txt в файл destination.txt

# Напишите тут ваш код


#_____________________________
# Открываем исходный файл для чтения в бинарном режиме
with open('source.txt', 'rb') as source_file:
    # Читаем содержимое исходного файла
    content = source_file.read()

# Открываем файл назначения для записи в бинарном режиме
with open('destination.txt', 'wb') as destination_file:
    # Записываем содержимое в файл назначения
    destination_file.write(content)
