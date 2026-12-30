# Создание и удаление директорий

# Напишите программу, которая создает новую директорию new_directory.
# Затем создает вложенную директорию parent_directory/child_directory.
# А затем удаляет созданные директории.

import os
import shutil

# Создание директории new_directory
# Напишите тут ваш код

# Создание вложенной директории parent_directory/child_directory
# Напишите тут ваш код

# Удаление директории new_directory
# Напишите тут ваш код

# Удаление вложенной директории parent_directory/child_directory
# Напишите тут ваш код


#_____________________________
import os
import shutil

# Создание директории new_directory
os.makedirs('new_directory')

# Создание вложенной директории parent_directory/child_directory
os.makedirs('parent_directory/child_directory')

# Удаление директории new_directory
shutil.rmtree('new_directory')

# Удаление вложенной директории parent_directory/child_directory
shutil.rmtree('parent_directory')
