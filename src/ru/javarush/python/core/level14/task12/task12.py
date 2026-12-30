# Отмена задачи

# Напишите асинхронную программу, которая создает задачу, выполняющую ожидание 5 секунд.
# Запустите её, подождите 1 секунду, затем отмените задачу и выведите сообщение о её отмене.
# Обработайте исключение CancelledError.

# Напишите тут ваш код


#_____________________________
import asyncio

async def long_running_task():
    try:
        print("Task started, will sleep for 5 seconds...")
        await asyncio.sleep(5)
        print("Task completed!")
    except asyncio.CancelledError:
        print("Task was cancelled.")

async def main():
    task = asyncio.create_task(long_running_task())
    await asyncio.sleep(1)
    task.cancel()
    try:
        await task
    except asyncio.CancelledError:
        print("Caught task cancellation.")

asyncio.run(main())
