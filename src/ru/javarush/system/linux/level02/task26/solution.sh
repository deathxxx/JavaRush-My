# # Создание группы "developers"


# # Добавление пользователей `user1` и `user2` в группу "developers"


# # Проверка, что пользователи добавлены в группу "developers"
# echo "Группы для user1:"


# echo "Группы для user2:"



#_____________________________
# Создание группы "developers"
groupadd developers

# Добавление пользователей `user1` и `user2` в группу "developers"
usermod -aG developers user1
usermod -aG developers user2

# Проверка, что пользователи добавлены в группу "developers"
echo "Группы для user1:"
groups user1

echo "Группы для user2:"
groups user2
