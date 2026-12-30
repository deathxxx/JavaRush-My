# # Создание нового пользователя с именем tester_user с помощью команды adduser


# # Смена shell для пользователя tester_user на /bin/zsh с использованием команды usermod


# # Проверка, изменен ли shell пользователя путем поиска строки в файле /etc/passwd
# grep -q "^tester_user:.*:/bin/zsh$" /etc/passwd


#_____________________________
# Создание нового пользователя с именем tester_user с помощью команды adduser
adduser --disabled-password --gecos "" tester_user

# Смена shell для пользователя tester_user на /bin/zsh с использованием команды usermod
usermod --shell /bin/zsh tester_user

# Проверка, изменен ли shell пользователя путем поиска строки в файле /etc/passwd
grep -q "^tester_user:.*:/bin/zsh$" /etc/passwd
