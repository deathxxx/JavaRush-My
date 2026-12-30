# Запись бинарных данных

# Напишите программу, которая читает изображение input_image.jpg и записывает его в другой файл output_image.jpg.

# Напишите тут ваш код


#_____________________________
# Чтение изображения input_image.jpg в бинарном режиме
with open('input_image.jpg', 'rb') as input_file:
    image_data = input_file.read()

# Запись данных в новый файл output_image.jpg
with open('output_image.jpg', 'wb') as output_file:
    output_file.write(image_data)
