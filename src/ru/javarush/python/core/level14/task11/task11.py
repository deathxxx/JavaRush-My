# Управление циклом событий

# Напишите асинхронную программу, которая создает две задачи.
# Первая задача должна печатать "Первая задача" и ждать 2 секунды,
# вторая задача должна печатать "Вторая задача" и ждать 3 секунды.
# Используйте asyncio.create_task() для создания задач и выполните их параллельно, дождавшись завершения обеих.

# Напишите тут ваш код


#_____________________________
import asyncio

async def task_one():
    print("Первая задача")
    await asyncio.sleep(2)

async def task_two():
    print("Вторая задача")
    await asyncio.sleep(3)

async def main():
    task1 = asyncio.create_task(task_one())
    task2 = asyncio.create_task(task_two())

    await asyncio.gather(task1, task2)

# Запуск основного события цикла
asyncio.run(main())
