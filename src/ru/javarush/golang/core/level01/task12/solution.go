// package main

// import "fmt"

// func main() {
// 	// TODO: Задайте значения переменных (название товара, цена, скидка) согласно условию задачи.
// 	product := ""
// 	price := 0
// 	discount := 0

// 	// TODO: Выведите ровно две строки в нужном формате, используя fmt.Printf.
// 	// TODO: В format string должны быть плейсхолдеры %s (для названия) и %d (для чисел).
// 	// TODO: Символ процента выведите через %% внутри format string.
// 	fmt.Printf("")
// }


// #_____________________________
package main

import "fmt"

func main() {
	product := "Notebook"
	price := 1200
	discount := 15

	// %% в format string нужен, чтобы вывести один символ '%'
	fmt.Printf("Product: %s\nPrice: %d руб., Discount: %d%%", product, price, discount)
}
