// package main

// import "fmt"

// func main() {
// 	var chargeLevel int

// 	// Читаем одно целое число.
// 	_, err := fmt.Scan(&chargeLevel)
// 	if err != nil {
// 		fmt.Print("ошибка ввода")
// 		return
// 	}

// 	result := chargeLevel
// 	// TODO: Вычислите квадрат значения chargeLevel и сохраните в result.

// 	fmt.Print(result)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var chargeLevel int

	// Считываем ровно одно целое число и сразу проверяем ошибку ввода.
	_, err := fmt.Scan(&chargeLevel)
	if err != nil {
		fmt.Print("ошибка ввода")
		return // при ошибке не продолжаем вычисления
	}

	fmt.Print(chargeLevel * chargeLevel)
}
