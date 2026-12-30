# # Создаем директорию task2 в домашней директории


# # Переходим в созданную директорию


# # Создаем файл testfile.txt и добавляем в него текст


# # Копируем файл testfile.txt в backup_testfile.txt


# # Отображаем содержимое текущей директории


# # Выводим содержимое файла backup_testfile.txt



#_____________________________
# Создаем директорию task2 в домашней директории
mkdir -p ~/task2

# Переходим в созданную директорию
cd ~/task2

# Создаем файл testfile.txt и добавляем в него текст
echo "Hello, Linux World!" > testfile.txt

# Копируем файл testfile.txt в backup_testfile.txt
cp testfile.txt backup_testfile.txt

# Отображаем содержимое текущей директории
ls

# Выводим содержимое файла backup_testfile.txt
cat backup_testfile.txt
