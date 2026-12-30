# from datetime import datetime
# import pytz

# # Получаем текущее время


# # Устанавливаем локальное время в UTC


# # Определяем часовые пояса


# # Переводим время из UTC в каждый из указанных часовых поясов и выводим результат



#_____________________________
from datetime import datetime
import pytz

# Получаем текущее время
local_time = datetime.now()

# Устанавливаем локальное время в UTC
utc_time = local_time.astimezone(pytz.utc)

# Определяем часовые пояса
timezones = {
    "US/Pacific": pytz.timezone("US/Pacific"),
    "Europe/London": pytz.timezone("Europe/London"),
    "Asia/Tokyo": pytz.timezone("Asia/Tokyo")
}

# Переводим время из UTC в каждый из указанных часовых поясов и выводим результат
for tz_name, tz in timezones.items():
    converted_time = utc_time.astimezone(tz)
    print(converted_time.strftime("%Y-%m-%d %H:%M:%S %Z"))
