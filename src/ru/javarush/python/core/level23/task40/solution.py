# import requests
# from bs4 import BeautifulSoup
# import csv
# import logging
# import os
# import time
# from requests.adapters import HTTPAdapter
# from requests.packages.urllib3.util.retry import Retry
#
# # Логирование
# logging.basicConfig(filename='scraper.log', level=logging.INFO,
#                     format='%(asctime)s - %(levelname)s - %(message)s')
#
# # Настройка HTTP сессии с повторными попытками: 429 (слишком много запросов) и ошибки
# # сервера повторяются с растущей задержкой, заголовок Retry-After соблюдается.
# # Таймаут чтения не повторяется (read=False): медленная страница сразу попадает
# # в обработку таймаута, а не держит скрейпер минуту на повторах.
# session = requests.Session()
# retry = Retry(total=5, backoff_factor=1, status_forcelist=[429, 500, 502, 503, 504],
#               read=False, respect_retry_after_header=True, raise_on_status=False)
# adapter = HTTPAdapter(max_retries=retry)
# session.mount('http://', adapter)
# session.mount('https://', adapter)
#
#
# # Функция для извлечения данных из таблицы: всегда возвращает пару (заголовки, строки),
# # даже если таблицы на странице нет
# def extract_table_data(soup):
#
#
#
# # Проверка структуры таблицы: заголовки должны совпадать с заголовками первой страницы
# # (иначе возвращается None и страница пропускается), а в строке должно быть столько же
# # ячеек, сколько колонок
# def check_structure(page, headers, expected_headers, data_rows):
#
#
#
# # Запись данных в CSV: файл дописывается после каждой страницы, поэтому уже собранные
# # данные переживают сбой на следующих страницах. Заголовок пишется один раз, в пустой файл.
# def write_to_csv(filename, headers, data_rows):
#
#
#
# # Основная функция скрейпинга
# def scrape_website(base_url, num_pages):
#
#
#
# BASE_URL = 'http://example.com'  # замените на URL вашего сайта
# NUM_PAGES = 5  # количество страниц для скрейпинга
# scrape_website(BASE_URL, NUM_PAGES)



#_____________________________
import requests
from bs4 import BeautifulSoup
import csv
import logging
import os
import time
from requests.adapters import HTTPAdapter
from requests.packages.urllib3.util.retry import Retry

# Логирование
logging.basicConfig(filename='scraper.log', level=logging.INFO,
                    format='%(asctime)s - %(levelname)s - %(message)s')

# Настройка HTTP сессии с повторными попытками: 429 (слишком много запросов) и ошибки
# сервера повторяются с растущей задержкой, заголовок Retry-After соблюдается.
# Таймаут чтения не повторяется (read=False): медленная страница сразу попадает
# в обработку таймаута, а не держит скрейпер минуту на повторах.
session = requests.Session()
retry = Retry(total=5, backoff_factor=1, status_forcelist=[429, 500, 502, 503, 504],
              read=False, respect_retry_after_header=True, raise_on_status=False)
adapter = HTTPAdapter(max_retries=retry)
session.mount('http://', adapter)
session.mount('https://', adapter)


# Функция для извлечения данных из таблицы: всегда возвращает пару (заголовки, строки),
# даже если таблицы на странице нет
def extract_table_data(soup):
    table = soup.find('table')
    if table is None:
        logging.warning('No table found on the page.')
        return [], []

    headers = [header.text.strip() for header in table.find_all('th')]
    data = []
    for row in table.find_all('tr'):
        cols = row.find_all('td')
        if cols:
            data.append([col.text.strip() for col in cols])

    return headers, data


# Проверка структуры таблицы: заголовки должны совпадать с заголовками первой страницы
# (иначе возвращается None и страница пропускается), а в строке должно быть столько же
# ячеек, сколько колонок
def check_structure(page, headers, expected_headers, data_rows):
    if headers != expected_headers:
        logging.warning(f"Table structure changed on page {page}: {headers} instead of {expected_headers}, page skipped")
        return None
    valid_rows = [row for row in data_rows if len(row) == len(expected_headers)]
    if len(valid_rows) < len(data_rows):
        logging.warning(f"Skipped {len(data_rows) - len(valid_rows)} malformed rows on page {page}")
    return valid_rows


# Запись данных в CSV: файл дописывается после каждой страницы, поэтому уже собранные
# данные переживают сбой на следующих страницах. Заголовок пишется один раз, в пустой файл.
def write_to_csv(filename, headers, data_rows):
    write_header = not os.path.exists(filename) or os.path.getsize(filename) == 0
    with open(filename, 'a', newline='', encoding='utf-8') as file:
        writer = csv.writer(file)
        if write_header:
            writer.writerow(headers)
        writer.writerows(data_rows)


# Основная функция скрейпинга
def scrape_website(base_url, num_pages):
    csv_file = 'scraped_data.csv'
    expected_headers = None
    for page in range(1, num_pages + 1):
        url = f"{base_url}/page/{page}"
        try:
            response = session.get(url, timeout=10)
            response.raise_for_status()  # HTTP ошибка если статус не 200
            soup = BeautifulSoup(response.content, 'html.parser')

            headers, data_rows = extract_table_data(soup)
            if not headers:
                logging.warning(f"No table headers on page {page}, page skipped")
                continue
            if expected_headers is None:
                expected_headers = headers

            data_rows = check_structure(page, headers, expected_headers, data_rows)
            if data_rows is None:
                continue
            if data_rows:
                write_to_csv(csv_file, expected_headers, data_rows)

            logging.info(f"Successfully scraped page {page}: {len(data_rows)} rows")

        except requests.exceptions.HTTPError as errh:
            if errh.response is not None and errh.response.status_code == 429:
                logging.error(f"Rate limit exceeded (429) on page {page} even after retries")
            else:
                logging.error(f"HTTP Error: {errh} on page {page}")
        except requests.exceptions.Timeout as errt:
            logging.error(f"Timeout Error: {errt} on page {page}")
        except requests.exceptions.ConnectionError as errc:
            logging.error(f"Error Connecting: {errc} on page {page}")
        except requests.exceptions.RequestException as err:
            logging.error(f"An unexpected error occurred: {err} on page {page}")
        except Exception:
            logging.exception(f"Unexpected error while processing page {page}")
        finally:
            # Пауза между запросами
            time.sleep(1)


BASE_URL = 'http://example.com'  # замените на URL вашего сайта
NUM_PAGES = 5  # количество страниц для скрейпинга
scrape_website(BASE_URL, NUM_PAGES)
