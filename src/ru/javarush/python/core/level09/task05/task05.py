# Защищайтесь.

# Создайте класс Car, который будет иметь публичный атрибут brand и защищенный атрибут _model.
# Добавьте методы для получения и установки значения защищенного атрибута _model.
# Создайте объект класса Car, установите значения атрибутов и выведите их на экран.

# Напишите тут ваш код


#_____________________________
class Car:
    def __init__(self, brand, model):
        self.brand = brand
        self._model = model

    def get_model(self):
        return self._model

    def set_model(self, model):
        self._model = model

# Создание объекта класса Car
car = Car("Toyota", "Camry")

# Установим новые значения для атрибутов
car.brand = "Honda"
car.set_model("Civic")

# Выводим значения атрибутов на экран
print(f"Brand: {car.brand}")
print(f"Model: {car.get_model()}")
