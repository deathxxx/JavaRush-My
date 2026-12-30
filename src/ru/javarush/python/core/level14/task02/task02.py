# Использование ThreadLocal

# Напишите программу, которая использует класс ThreadLocal для хранения данных, уникальных для каждого потока.

# Напишите тут ваш код


#_____________________________
import threading

# Создаем объект ThreadLocal
thread_local_data = threading.local()

# Функция, работающая с ThreadLocal данными
def process_data():
    thread_local_data.value = threading.current_thread().name
    print(f"Hello from {thread_local_data.value}")

# Функция для потока
def thread_function():
    process_data()

# Создаем несколько потоков
threads = []
for i in range(5):
    thread = threading.Thread(target=thread_function, name=f"Thread-{i}")
    threads.append(thread)
    thread.start()

# Ожидаем завершения всех потоков
for thread in threads:
    thread.join()
