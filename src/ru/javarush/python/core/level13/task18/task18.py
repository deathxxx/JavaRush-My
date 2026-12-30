# OpenWeatherMap API

# Напишите программу, которая использует OpenWeatherMap API для получения текущей погоды в указанном городе.

# Напишите тут ваш код


#_____________________________
import requests

def get_weather(city_name, api_key):
    base_url = "http://api.openweathermap.org/data/2.5/weather"
    params = {
        'q': city_name,
        'appid': api_key,
        'units': 'metric'  # For temperature in Celsius
    }
    response = requests.get(base_url, params=params)
    if response.status_code == 200:
        weather_data = response.json()
        print(f"Current temperature in {city_name}: {weather_data['main']['temp']}°C")
        print(f"Weather description: {weather_data['weather'][0]['description']}")
    else:
        print(f"Error: {response.status_code} - {response.json()['message']}")

# Replace 'your_api_key' with your actual OpenWeatherMap API key
api_key = 'your_api_key'
city_name = input("Enter the city name: ")
get_weather(city_name, api_key)
