// package main

// import "fmt"

// //

// func main() {
// 	var price int
// 	var promo string
// 	var isStudent int
// 	fmt.Scan(&price, &promo, &isStudent)

// 	// Guard clauses: отсекаем мусор до расчётов.
// 	if price <= 0 {
// 		fmt.Print("invalid price")
// 		return
// 	}
// 	if isStudent != 0 && isStudent != 1 {
// 		fmt.Print("invalid student flag")
// 		return
// 	}

// 	discount := 0

// 	// Базовая скидка зависит только от промокода.
// 	switch promo {
// 	case "SAVE10":
// 		// TODO: Установите базовую скидку для промокода SAVE10.
// 	case "SAVE20":
// 		// TODO: Установите базовую скидку для промокода SAVE20.
// 	case "-":
// 		// TODO: Установите базовую скидку при отсутствии промокода.
// 	default:
// 		fmt.Print("invalid promo")
// 		return
// 	}

// 	// Студентская скидка добавляется, но не поверх SAVE20.
// 	if isStudent == 1 && promo != "SAVE20" {
// 		// TODO: Добавьте дополнительную скидку для студента по условию задачи.
// 	}

// 	final := price - price*discount/100
// 	fmt.Print(final)
// }


// #_____________________________
package main

import "fmt"

// 

func main() {
	var price int
	var promo string
	var isStudent int
	fmt.Scan(&price, &promo, &isStudent)

	// Guard clauses: отсекаем мусор до расчётов.
	if price <= 0 {
		fmt.Print("invalid price")
		return
	}
	if isStudent != 0 && isStudent != 1 {
		fmt.Print("invalid student flag")
		return
	}

	discount := 0

	// Базовая скидка зависит только от промокода.
	switch promo {
	case "SAVE10":
		discount = 10
	case "SAVE20":
		discount = 20
	case "-":
		discount = 0
	default:
		fmt.Print("invalid promo")
		return
	}

	// Студентская скидка добавляется, но не поверх SAVE20.
	if isStudent == 1 && promo != "SAVE20" {
		discount += 5
	}

	final := price - price*discount/100
	fmt.Print(final)
}
