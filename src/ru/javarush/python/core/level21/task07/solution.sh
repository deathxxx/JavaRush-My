# Шаг 1: Создаем новое виртуальное окружение с именем "myenv"

# Шаг 2: Активируем виртуальное окружение

# Шаг 3: Устанавливаем библиотеки pandas и openpyxl с помощью pip

# Шаг 4: Проверяем установку, выводя версии pandas и openpyxl

#_____________________________________

# Шаг 1: Создаем новое виртуальное окружение с именем "myenv"
python3 -m venv myenv

# Шаг 2: Активируем виртуальное окружение
source myenv/bin/activate

# Шаг 3: Устанавливаем библиотеки pandas и openpyxl с помощью pip
pip install pandas openpyxl

# Шаг 4: Проверяем установку, выводя версии pandas и openpyxl
pip show pandas | grep Version
pip show openpyxl | grep Version