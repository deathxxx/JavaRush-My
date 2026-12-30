# Режимы доступа

# Напишите программу, которая создает или открывает файл example.txt в режиме записи и
# записывает в него строку "Hello, World!".
# Затем откройте файл в режиме добавления и добавьте строку "Appended text.".

# Напишите тут ваш код


#_____________________________
# Открытие файла в режиме записи и запись строки "Hello, World!"
file = open('example.txt', 'w')
file.write("Hello, World!")
file.close()

# Открытие файла в режиме добавления и добавление строки "Appended text."
file = open('example.txt', 'a')
file.write("Appended text.")
file.close()
