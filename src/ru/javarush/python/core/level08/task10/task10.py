# Многократый декоратор.

# Напишите программу, которая создает декоратор для повторного вызова функции заданное количество раз.
# Программа должна:
# Определить декоратор repeat(num_times), который принимает количество повторов в качестве аргумента.
# Применить декоратор к функции say_hello(name), которая выводит приветственное сообщение.
# Вызвать функцию say_hello(name).

# Напишите тут ваш код


#_____________________________
def repeat(num_times):
    def decorator(func):
        def wrapper(*args, **kwargs):
            for _ in range(num_times):
                func(*args, **kwargs)
        return wrapper
    return decorator

@repeat(3)
def say_hello(name):
    print(f"Hello, {name}!")

say_hello("Alice")
