# Исключение несериализуемых полей

# Напишите класс, который содержит несериализуемые поля, такие как открытые файлы или базы данных,
# и реализуйте методы __getstate__() и __setstate__(),
# чтобы исключить эти поля при сериализации и восстановить их при десериализации.

# Напишите тут ваш код


#_____________________________
import os
import pickle


class FileReader:
    def __init__(self, filepath):
        self.filepath = filepath
        # Открытый файл - несериализуемое поле
        self.file = open(filepath, 'r', encoding='utf-8')
        self.data = self.file.read()

    def __getstate__(self):
        state = self.__dict__.copy()
        # Исключаем открытый файл из сериализуемого состояния
        del state['file']
        return state

    def __setstate__(self, state):
        self.__dict__.update(state)
        # Заново открываем файл, исключённый при сериализации
        self.file = open(self.filepath, 'r', encoding='utf-8')

    def close(self):
        self.file.close()


# Демонстрация работы
filepath = 'example.txt'
with open(filepath, 'w', encoding='utf-8') as f:
    f.write('Данные из файла')

obj = FileReader(filepath)

try:
    pickle.dumps(obj.file)
except TypeError as e:
    print('Открытый файл сам по себе не сериализуется:', e)

print('Поля объекта:', sorted(obj.__dict__))
print('Поля в сериализуемом состоянии:', sorted(obj.__getstate__()))

serialized_obj = pickle.dumps(obj)
deserialized_obj = pickle.loads(serialized_obj)

print('Поля восстановленного объекта:', sorted(deserialized_obj.__dict__))
print('Файл снова открыт:', not deserialized_obj.file.closed)
print('Данные после десериализации:', deserialized_obj.data)
print('Прочитано из заново открытого файла:', deserialized_obj.file.read())

obj.close()
deserialized_obj.close()
os.remove(filepath)
