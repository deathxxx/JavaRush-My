# Использование многопроцессорности

# Напишите программу, которая создает 4 параллельных процесса.
# Каждый процесс должен печатать свое имя и текущий идентификатор процесса.
# Используйте модуль multiprocessing.

# Напишите тут ваш код


#_____________________________
import multiprocessing
import os

def worker(name):
    print(f'Process name: {name}, PID: {os.getpid()}')


if __name__ == "__main__":
    processes = []
    for i in range(4):
        process_name = f'Process-{i+1}'
        p = multiprocessing.Process(target=worker, args=(process_name,))
        processes.append(p)
        p.start()

    for p in processes:
        p.join()
