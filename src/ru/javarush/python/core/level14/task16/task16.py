# АКМ для работы с файлами

# Используйте библиотеку aiofiles для создания асинхронного контекстного менеджера,
# который будет открывать файл, записывать в него строку "Асинхронная запись в файл" и закрывать файл.

# Напишите тут ваш код


#_____________________________
import aiofiles
import asyncio

async def write_to_file(filename):
    async with aiofiles.open(filename, mode='w', encoding='utf-8') as file:
        await file.write("Асинхронная запись в файл")

# Пример использования
async def main():
    await write_to_file("example.txt")

# Запуск асинхронной функции
asyncio.run(main())
