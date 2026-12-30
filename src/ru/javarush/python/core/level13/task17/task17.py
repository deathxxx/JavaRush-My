# Google Maps API

# Напишите программу, которая использует Google Maps API для получения координат (широта и долгота) по указанному адресу.

# Напишите тут ваш код


#_____________________________
import requests

def get_coordinates(address, api_key):
    base_url = "https://maps.googleapis.com/maps/api/geocode/json"
    params = {
        "address": address,
        "key": api_key
    }
    try:
        response = requests.get(base_url, params=params, timeout=10)
    except requests.RequestException as error:
        print(f"Failed to connect to the API: {error}")
        return None
    if response.status_code == 200:
        data = response.json()
        if data['status'] == 'OK':
            location = data['results'][0]['geometry']['location']
            return location['lat'], location['lng']
        else:
            print(f"Error: {data['status']}")
    else:
        print(f"Failed to connect to the API, status code: {response.status_code}")
    return None

# Replace 'YOUR_API_KEY' with your actual Google Maps API key
API_KEY = 'YOUR_API_KEY'
address = input("Введите адрес: ")
coordinates = get_coordinates(address, API_KEY)
if coordinates is not None:
    latitude, longitude = coordinates
    print(f"Coordinates for '{address}': Latitude = {latitude}, Longitude = {longitude}")
else:
    print(f"Could not get coordinates for '{address}'")
