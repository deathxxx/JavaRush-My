# Использование Future

# Напишите асинхронную функцию, которая принимает объект Future
# и устанавливает для него результат после задержки в 1 секунду.
# Создайте цикл событий, объект Future и используйте функцию для установки результата.
# Затем выведите результат Future на экран.

# Напишите тут ваш код


#_____________________________
import asyncio

async def set_future_result(future):
    await asyncio.sleep(1)
    future.set_result('Result after 1 second')

async def main():
    loop = asyncio.get_running_loop()
    future = loop.create_future()
    
    await set_future_result(future)
    print(future.result())

asyncio.run(main())
