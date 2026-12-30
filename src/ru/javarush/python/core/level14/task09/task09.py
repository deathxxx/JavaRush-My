# Создание и получение цикла событий

# Напишите программу, которая создает новый цикл событий, устанавливает его как текущий и печатает его.
# Затем создайте еще один новый цикл событий и снова установите его как текущий.
# Убедитесь, что вы правильно меняете циклы событий.

# Напишите тут ваш код


#_____________________________
import asyncio

# Создаем первый цикл событий
first_event_loop = asyncio.new_event_loop()
asyncio.set_event_loop(first_event_loop)
print("First event loop:", first_event_loop)

# Создаем второй цикл событий
second_event_loop = asyncio.new_event_loop()
asyncio.set_event_loop(second_event_loop)
print("Second event loop:", second_event_loop)
