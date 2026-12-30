# Переопределение метода

# Создайте классы M, N, и O, где N и O наследуют от M.
# В каждом классе определите метод action, который выводит имя класса
# и вызывает метод родительского класса с помощью super().
# Проверьте порядок вызова методов, создав экземпляр класса N и вызвав метод action.

# Напишите тут ваш код


#_____________________________
class M:
    def action(self):
        print("Class M action")

class N(M):
    def action(self):
        print("Class N action")
        super().action()

class O(M):
    def action(self):
        print("Class O action")
        super().action()

n = N()
n.action()
