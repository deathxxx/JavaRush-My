// package main

// import "fmt"

// func main() {
// 	// Исходные данные заданы прямо в коде и имеют тип int (без stdin).
// 	var price int = 1999
// 	var discountPercent int = 15
// 	var quantity int = 3

// 	// TODO: Вычислите discountAmount целочисленно по условию (без float), со скобками для приоритета операций.
// 	discountAmount := 0

// 	// TODO: Вычислите finalPrice как цену после скидки, используя discountAmount.
// 	finalPrice := 0

// 	// TODO: Вычислите total как итоговую стоимость всех товаров, используя finalPrice и quantity.
// 	total := 0

// 	// Вывод строго: discountAmount finalPrice total.
// 	fmt.Print(discountAmount, " ", finalPrice, " ", total)
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Исходные данные заданы прямо в коде и имеют тип int (без stdin).
	var price int = 1999
	var discountPercent int = 15
	var quantity int = 3

	// Скобки обязательны по условию: сначала умножение, потом деление.
	// Деление целочисленное: дробная часть отбрасывается.
	discountAmount := (price * discountPercent) / 100
	finalPrice := price - discountAmount
	total := finalPrice * quantity

	// Вывод строго: discountAmount finalPrice total.
	fmt.Print(discountAmount, " ", finalPrice, " ", total)
}
