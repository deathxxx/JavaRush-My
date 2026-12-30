# Запуск и остановка цикла событий

# Напишите программу, которая запускает цикл событий в бесконечном режиме.
# Запланируйте остановку цикла через 3 секунды, используя метод call_later.
# Публикация состояния запущен ли цикл до и после вызова метода stop().

# Напишите тут ваш код


#_____________________________
import asyncio

def stop_loop():
    print(f"Статус работы цикла перед stop: {loop.is_running()}")
    loop.stop()
    print(f"Статус работы цикла после stop: {loop.is_running()}")

async def main():
    loop.call_later(3, stop_loop)

loop = asyncio.new_event_loop()
asyncio.set_event_loop(loop)
loop.create_task(main())
loop.run_forever()
