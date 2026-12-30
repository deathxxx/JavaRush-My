# Использование энкодера

# Напишите программу, которая сериализует объект Python, содержащий дату и время, в JSON-строку
# с использованием пользовательского кодера для преобразования объектов datetime в строковый формат ISO.

# Напишите тут ваш код


#_____________________________
import json
from datetime import datetime

class DateTimeEncoder(json.JSONEncoder):
    def default(self, obj):
        if isinstance(obj, datetime):
            return obj.isoformat()
        return super().default(obj)

data = {
    'name': 'John Doe',
    'timestamp': datetime.now()
}

json_str = json.dumps(data, cls=DateTimeEncoder)
print(json_str)
