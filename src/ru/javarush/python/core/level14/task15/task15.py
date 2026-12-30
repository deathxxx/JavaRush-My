# Асинхронный контекстный менеджер

# Напишите асинхронный контекстный менеджер, который будет печатать сообщения при входе и выходе из контекста.
# Внутри контекста выполните асинхронную задержку на 2 секунды и выведите сообщение "Внутри контекста".

# Напишите тут ваш код


#_____________________________
import asyncio

class AsyncContextManager:
    async def __aenter__(self):
        print("Входим в контекст")
        return self

    async def __aexit__(self, exc_type, exc_value, traceback):
        print("Выходим из контекста")

    async def do_work(self):
        await asyncio.sleep(2)
        print("Внутри контекста")

async def main():
    async with AsyncContextManager() as manager:
        await manager.do_work()

asyncio.run(main())
