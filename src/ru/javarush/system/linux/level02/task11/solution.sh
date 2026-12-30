# # Создание группы project_team


# # Создание пользователя mike


# # Создание пользователя sara


# # Добавление mike в группу project_team


# # Добавление sara в группу project_team


# # Вывод информации о принадлежности mike к группам


# # Вывод информации о принадлежности sara к группам



#_____________________________
# Создание группы project_team
groupadd project_team

# Создание пользователя mike
useradd -m mike

# Создание пользователя sara
useradd -m sara

# Добавление mike в группу project_team
usermod -aG project_team mike

# Добавление sara в группу project_team
usermod -aG project_team sara

# Вывод информации о принадлежности mike к группам
groups mike

# Вывод информации о принадлежности sara к группам
groups sara
