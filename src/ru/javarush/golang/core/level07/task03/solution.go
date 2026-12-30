// package main

// import "fmt"

// func main() {
// 	// Все суммы храним в центах, поэтому используем int64.
// 	var incomeCents int64
// 	var expenseCents int64
// 	fmt.Scan(&incomeCents, &expenseCents)

// 	// Баланс тоже строго int64 (никаких int/float).
// 	var balanceCents int64
// 	// TODO: вычислите balanceCents как incomeCents - expenseCents (все переменные int64)

// 	// Первая строка "квитанции": значение баланса + его тип через %T.
// 	fmt.Printf("balanceCents=%d type=%T\n", balanceCents, 0)
// 	// TODO: выведите тип именно balanceCents через %T (не используйте литералы)

// 	// Вторая строка: статус по знаку баланса (строго одно слово).
// 	fmt.Println("status")
// 	// TODO: определите статус по balanceCents через if/else if/else и выведите profit/loss/zero
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Все суммы храним в центах, поэтому используем int64.
	var incomeCents int64
	var expenseCents int64
	fmt.Scan(&incomeCents, &expenseCents)

	// Баланс тоже строго int64 (никаких int/float).
	var balanceCents int64 = incomeCents - expenseCents

	// Первая строка "квитанции": значение баланса + его тип через %T.
	fmt.Printf("balanceCents=%d type=%T\n", balanceCents, balanceCents)

	// Вторая строка: статус по знаку баланса (строго одно слово).
	if balanceCents > 0 {
		fmt.Println("profit")
	} else if balanceCents < 0 {
		fmt.Println("loss")
	} else {
		fmt.Println("zero")
	}
}
