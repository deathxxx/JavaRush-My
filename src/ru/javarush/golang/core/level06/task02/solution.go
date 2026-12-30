// package main

// import "fmt"

// func main() {
// 	total := 0
// 	fmt.Scan(&total)

// 	discount := 0
// 	// TODO: Реализуйте правило расчёта скидки по условию задачи (discount должен быть доступен после if).
// 	if total >= 0 {
// 		// TODO: Назначьте discount корректное значение через обычное присваивание (=), без переобъявления (:=).
// 		discount = 0
// 	} else {
// 		// TODO: Назначьте discount корректное значение через обычное присваивание (=), без переобъявления (:=).
// 		discount = 0
// 	}

// 	// TODO: Вычислите finalTotal после if как total - discount (отдельной переменной).
// 	finalTotal := total

// 	fmt.Printf("%d %d\n", discount, finalTotal)
// }


// #_____________________________
package main

import "fmt"

func main() {
	total := 0
	fmt.Scan(&total)

	discount := 0 // объявляем заранее, чтобы была доступна после if (без shadowing)
	if total >= 1000 {
		discount = 100 // внутри if только присваиваем через =
	} else {
		discount = 0 // внутри if только присваиваем через =
	}

	finalTotal := total - discount // считаем после if отдельной переменной

	fmt.Printf("%d %d\n", discount, finalTotal)
}
