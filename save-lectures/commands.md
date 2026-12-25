pip install playwright

python grab_3.py urls.txt --selector "div.page__content" --wait-for "div.page__content > router-outlet + *"

python grab_4.py urls.txt --selector "div.page__content" --wait-for "div.page__content > router-outlet + *"

python grab_5.py urls.txt --selector "div.page__content:has(article.article)" --force

python grab_5.py urls.txt --selector "div.page__content:has(article.article)" --scroll-pause 0.15 --delay 0 --force




python grab_5.py urls.txt --selector "div.page__content:has(article.article)" --login --force --scroll-pause 0.15 --delay 0




start chrome --user-data-dir="%cd%\chrome-profile" "https://javarush.com/login"

python grab_5.py urls.txt --selector "div.page__content:has(article.article)" --force --scroll-pause 0.15 --delay 0