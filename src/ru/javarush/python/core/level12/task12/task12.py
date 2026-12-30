# Проверка существования файла

# Напишите программу, которая проверяет, существует ли файл example.txt, и если существует, удаляет его.

# Напишите тут ваш код


#_____________________________
import os

file_path = 'example.txt'

if os.path.exists(file_path):
    os.remove(file_path)
    print(f'Файл {file_path} был удалён.')
else:
    print(f'Файл {file_path} не существует.')
