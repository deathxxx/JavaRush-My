# Google Cloud Vision API

# Напишите программу, которая использует Google Cloud Vision API для анализа изображения и распознавания объектов.

# Напишите тут ваш код


#_____________________________
# from google.cloud import vision
# import io
#
# def detect_objects(image_path):
#     # Create a client
#     client = vision.ImageAnnotatorClient()
#
#     # Load the image
#     with io.open(image_path, 'rb') as image_file:
#         content = image_file.read()
#
#     image = vision.Image(content=content)
#
#     # Perform object detection
#     response = client.object_localization(image=image)
#     localized_object_annotations = response.localized_object_annotations
#
#     # Print the results
#     print('Objects detected:')
#     for obj in localized_object_annotations:
#         print(f'\n{obj.name} (confidence: {obj.score})')
#         print('Bounding polygon vertices:')
#         for vertex in obj.bounding_poly.normalized_vertices:
#             print(f' - ({vertex.x}, {vertex.y})')
#
#     if response.error.message:
#         raise Exception(f'{response.error.message}')
#
#
# image_path = 'path_to_your_image.jpg'
# detect_objects(image_path)
#______________________________

from google.cloud import vision
import io
import tkinter as tk
from tkinter import filedialog


def detect_objects(image_path):
    client = vision.ImageAnnotatorClient()
    with io.open(image_path, 'rb') as image_file:
        content = image_file.read()
    image = vision.Image(content=content)
    response = client.object_localization(image=image)

    if response.error.message:
        raise Exception(f'{response.error.message}')

    localized_object_annotations = response.localized_object_annotations
    print('Objects detected:')
    for obj in localized_object_annotations:
        print(f'\n{obj.name} (confidence: {obj.score})')
        print('Bounding polygon vertices:')
        for vertex in obj.bounding_poly.normalized_vertices:
            print(f' - ({vertex.x}, {vertex.y})')


# File upload dialog
root = tk.Tk()
root.withdraw()
image_path = filedialog.askopenfilename(
    title='Выберите изображение',
    filetypes=[('Images', '*.jpg *.jpeg *.png *.webp'), ('All files', '*.*')]
)

if image_path:
    detect_objects(image_path)
else:
    print('Файл не выбран')