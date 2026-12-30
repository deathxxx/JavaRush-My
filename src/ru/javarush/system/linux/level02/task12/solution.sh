# # Создание группы `design_team`


# # Создание пользователя `john`


# # Добавление пользователя `john` в группу `design_team`


# # Удаление пользователя `john` из группы `design_team`


# # Удаление созданной группы `design_team`


# # Проверка, что группы `design_team` больше не существует



#_____________________________
# Создание группы `design_team`
groupadd design_team

# Создание пользователя `john`
useradd john

# Добавление пользователя `john` в группу `design_team`
usermod -aG design_team john

# Удаление пользователя `john` из группы `design_team`
gpasswd -d john design_team

# Удаление созданной группы `design_team`
groupdel design_team

# Проверка, что группы `design_team` больше не существует
getent group
