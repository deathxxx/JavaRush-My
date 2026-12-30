# Использование класса Timer

# Напишите программу, которая использует класс Timer для выполнения функции с задержкой
# и демонстрирует отмену таймера до его срабатывания.

# Напишите тут ваш код


#_____________________________
import threading
import time

class Timer:
    def __init__(self, interval, function, *args, **kwargs):
        self.interval = interval
        self.function = function
        self.args = args
        self.kwargs = kwargs
        self.thread = None

    def start(self):
        self.thread = threading.Timer(self.interval, self.function, self.args, self.kwargs)
        self.thread.start()

    def cancel(self):
        if self.thread:
            self.thread.cancel()

def my_function():
    print("Таймер сработал!")

# Создаем экземпляр Timer с интервалом 5 секунд
t = Timer(5, my_function)

# Запускаем таймер
print("Запуск таймера")
t.start()

# Ждем 2 секунды, затем отменяем таймер
time.sleep(2)
print("Отмена таймера")
t.cancel()
