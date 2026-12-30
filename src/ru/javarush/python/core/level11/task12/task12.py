# Перегрузка операторов индексации

# Напишите класс Matrix, который будет представлять двумерную матрицу и поддерживать перегрузку операторов индексации ([]).
# Реализуйте методы __getitem__ и __setitem__.

class Matrix:

# Напишите тут ваш код



# Пример использования
matrix = Matrix(3, 3)
matrix[0, 0] = 1
print(matrix[0, 0])  # Вывод: 1


#_____________________________
class Matrix:
    def __init__(self, rows, cols, fill_value=0):
        self.rows = rows
        self.cols = cols
        self.data = [[fill_value for _ in range(cols)] for _ in range(rows)]
    
    def _check_indices(self, indices):
        if not isinstance(indices, tuple) or len(indices) != 2:
            raise TypeError("Индекс матрицы должен быть парой: matrix[row, col]")
        row, col = indices
        if not isinstance(row, int) or not isinstance(col, int):
            raise TypeError("Индексы строки и столбца должны быть целыми числами")
        if not (0 <= row < self.rows and 0 <= col < self.cols):
            raise IndexError("Index out of range")
        return row, col

    def __getitem__(self, indices):
        row, col = self._check_indices(indices)
        return self.data[row][col]

    def __setitem__(self, indices, value):
        row, col = self._check_indices(indices)
        self.data[row][col] = value

# Пример использования
matrix = Matrix(3, 3)
matrix[0, 0] = 1
print(matrix[0, 0])  # Вывод: 1
