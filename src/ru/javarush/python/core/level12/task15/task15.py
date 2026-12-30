# Сериализация помощью pickle

# Напишите программу, которая сериализует и десериализует объект Python с использованием модуля pickle.
# Объектом для сериализации будет словарь, содержащий информацию о студенте: имя, возраст и статус студента.

# Напишите тут ваш код

# Объект для сериализации
student_info = {
    'name': 'John Doe',
    'age': 20,
    'status': 'student'
}

# Напишите тут ваш код


#_____________________________
import pickle

# Объект для сериализации
student_info = {
    'name': 'John Doe',
    'age': 20,
    'status': 'student'
}

# Сериализация объекта
with open('student_info.pkl', 'wb') as f:
    pickle.dump(student_info, f)

# Десериализация объекта
with open('student_info.pkl', 'rb') as f:
    loaded_student_info = pickle.load(f)

print(loaded_student_info)
