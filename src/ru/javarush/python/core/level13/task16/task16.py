# Отправка почты с использованием SMTP

# Напишите программу, которая подключается к SMTP-серверу, аутентифицируется и отправляет письмо.

# Напишите тут ваш код


#_____________________________
import smtplib
from email.mime.multipart import MIMEMultipart
from email.mime.text import MIMEText

# Настройки
smtp_server = 'smtp.example.com'
smtp_port = 587
username = 'your_email@example.com'
password = 'your_password'
from_email = 'your_email@example.com'
to_email = 'recipient@example.com'
subject = 'Тема письма'
body = 'Это тело письма'

# Создание сообщения
msg = MIMEMultipart()
msg['From'] = from_email
msg['To'] = to_email
msg['Subject'] = subject
msg.attach(MIMEText(body, 'plain'))

# Подключение к SMTP-серверу и отправка письма
server = None  # Соединения пока нет: если подключиться не удастся, закрывать будет нечего
try:
    server = smtplib.SMTP(smtp_server, smtp_port, timeout=10)
    server.starttls()  # Установим соединение TLS
    server.login(username, password)
    server.sendmail(from_email, to_email, msg.as_string())
    print("Письмо успешно отправлено")
except smtplib.SMTPAuthenticationError as e:
    print(f"Ошибка аутентификации: неверный логин или пароль ({e})")
except smtplib.SMTPServerDisconnected as e:
    print(f"Соединение с сервером потеряно: {e}")
except smtplib.SMTPConnectError as e:
    print(f"Сервер отказал в подключении: {e}")
except smtplib.SMTPException as e:
    print(f"Ошибка при отправке письма: {e}")
except OSError as e:  # Сервер недоступен, обрыв сети, истёк таймаут
    print(f"Не удалось подключиться к SMTP-серверу: {e}")
finally:
    # Закрываем соединение, только если оно было создано
    if server is not None:
        try:
            server.quit()
        except OSError:
            server.close()  # Сервер уже отключился — просто освобождаем сокет
