# Выполнение GET-запроса с использованием http.client

# Напишите программу, которая выполняет GET-запрос на сервер, читает и выводит ответ.
# Программа должна обрабатывать возможные ошибки.

# Напишите тут ваш код


#_____________________________
import http.client

def get_request(host, path):
    try:
        connection = http.client.HTTPConnection(host)
        connection.request("GET", path)
        response = connection.getresponse()
        
        if response.status == 200:
            data = response.read()
            print(data.decode('utf-8'))
        else:
            print(f"Error: {response.status}, {response.reason}")

    except http.client.HTTPException as e:
        print(f"HTTP error occurred: {e}")
    except Exception as e:
        print(f"An error occurred: {e}")
    finally:
        connection.close()

# Example usage
host = "example.com"
path = "/"
get_request(host, path)
