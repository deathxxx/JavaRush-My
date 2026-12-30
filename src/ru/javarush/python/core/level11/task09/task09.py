# Создание простого итератора

# Напишите класс SimpleIterator, который будет итерироваться по последовательности целых чисел от start до end включительно.
# Реализуйте методы __iter__ и __next__.

# Напишите тут ваш код


#_____________________________
class SimpleIterator:
    def __init__(self, start, end):
        self.start = start
        self.end = end
        self.current = start

    def __iter__(self):
        return self

    def __next__(self):
        if self.current > self.end:
            raise StopIteration
        else:
            self.current += 1
            return self.current - 1

# Пример использования
# for num in SimpleIterator(1, 5):
#     print(num)
