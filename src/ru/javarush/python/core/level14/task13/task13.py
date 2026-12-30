# Использование объекта Future

# Напишите программу, которая создает объект Future и устанавливает для него результат через 3 секунды.
# Используйте метод set_result для установки результата и выведите результат объекта Future после его завершения.

# Напишите тут ваш код


#_____________________________
import asyncio

async def set_future_result(fut):
    await asyncio.sleep(3)
    fut.set_result('Hello, Future!')

async def main():
    fut = asyncio.Future()
    await asyncio.gather(set_future_result(fut))
    print(fut.result())

asyncio.run(main())
