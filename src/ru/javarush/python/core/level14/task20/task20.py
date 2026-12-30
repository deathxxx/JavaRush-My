# Асинхронное программирование

# Напишите асинхронную программу, которая выполняет 30 задач параллельно.
# Каждая задача должна ожидать 2 секунды и затем выводить своё сообщение "Task n done", где n - номер задачи.
# Используйте модуль asyncio.

# Напишите тут ваш код


#_____________________________
import asyncio

async def task(n):
    await asyncio.sleep(2)
    print(f"Task {n} done")

async def main():
    tasks = [task(i) for i in range(1, 31)]
    await asyncio.gather(*tasks)

asyncio.run(main())
