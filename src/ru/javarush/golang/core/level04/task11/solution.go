// package main

// import "fmt"

// func main() {
// 	var slug string
// 	fmt.Scan(&slug)

// 	pos := -1

// 	// TODO: Найдите индекс первого символа '-' в строке slug.
// 	// TODO: Обход должен быть через: for i, v := range slug
// 	// TODO: При первом совпадении (v == '-') сохраните индекс i в pos и сразу выйдите из цикла через break.
// 	// TODO: Если дефиса нет — pos должен остаться равным -1.

// 	fmt.Print(pos)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var slug string
	fmt.Scan(&slug)

	pos := -1
	for i, v := range slug { // i — индекс в байтах (для UTF-8), v — rune
		if v == '-' {
			pos = i
			break // важно: сразу прекращаем поиск после первого дефиса
		}
	}

	fmt.Print(pos)
}
