# import requests
#
# # URL для получения данных о криптовалютах из CoinGecko API
# url = "https://api.coingecko.com/api/v3/coins/markets"
# params = {
#     'vs_currency': 'usd',
#     'order': 'market_cap_desc',
#     'per_page': 100,
#     'page': 1,
#     'sparkline': 'false'
# }

# Выполнение запроса к API


# Сортировка криптовалют по текущей цене в порядке убывания


# Вывод информации о пяти самых дорогих криптовалютах



#_____________________________
import requests

# URL для получения данных о криптовалютах из CoinGecko API
url = "https://api.coingecko.com/api/v3/coins/markets"
params = {
    'vs_currency': 'usd',
    'order': 'market_cap_desc',
    'per_page': 100,
    'page': 1,
    'sparkline': 'false'
}

# Выполнение запроса к API
response = requests.get(url, params=params)
cryptocurrencies = response.json()

# Сортировка криптовалют по текущей цене в порядке убывания
sorted_cryptocurrencies = sorted(cryptocurrencies, key=lambda x: x['current_price'], reverse=True)

# Вывод информации о пяти самых дорогих криптовалютах
print("Топ 5 самых дорогих криптовалют:")
for crypto in sorted_cryptocurrencies[:5]:
    print(f"Название: {crypto['name']}, Текущая цена: ${crypto['current_price']}, Рыночная капитализация: ${crypto['market_cap']}")
