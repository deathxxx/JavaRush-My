# Зона видимости переменной.

# Исправьте код, чтобы последний print выводил исключение.

def bar(i):
    if i == 1:
        raise KeyError(1)
    if i == 2:
        raise ValueError(2)

def bad():
    try:
        bar(1)
    except KeyError as e:
        print('key error')
    except ValueError as e:
        print('value error')
    print(e)  # This should raise an exception because e is not defined in this scope

bad()



#_____________________________
def bar(i):
    if i == 1:
        raise KeyError(1)
    if i == 2:
        raise ValueError(2)

def bad():
    e = None  # e объявлена до try и видна после блока обработки исключений
    try:
        bar(1)
    except KeyError as err:  # имя из "as" Python удаляет в конце except, поэтому оно другое
        e = err
        print('key error')
    except ValueError as err:
        e = err
        print('value error')
    print(e)

bad()
