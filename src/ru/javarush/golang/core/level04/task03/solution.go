// package main

// import "fmt"

// func main() {
// 	var itemsCount int
// 	fmt.Scan(&itemsCount)

// 	totalSum := 0

// 	// TODO: Реализуйте суммирование покупок без сохранения списка значений.
// 	// Подсказка по структуре: в цикле нужно itemsCount раз считать одно число и сразу учесть его в totalSum.
// 	for i := 0; i < itemsCount; i++ {
// 		var price int

// 		// TODO: Прочитайте цену покупки в переменную price через fmt.Scan(&price).

// 		// TODO: Сразу добавьте price к totalSum (накапливайте сумму в int-переменной).

// 		_ = price
// 	}

// 	// Выводим только итоговую сумму (без текста).
// 	fmt.Print(totalSum)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var itemsCount int
	fmt.Scan(&itemsCount)

	totalSum := 0

	// Суммируем сразу при чтении, не сохраняя весь список покупок. 
	for i := 0; i < itemsCount; i++ {
		var price int
		fmt.Scan(&price)
		totalSum += price
	}

	// Выводим только итоговую сумму.
	fmt.Print(totalSum)
}
