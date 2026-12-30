// package main

// import "fmt"

// func main() {
// 	var status string
// 	var paid, shipped int

// 	fmt.Scan(&status, &paid, &shipped)

// 	// Отмена имеет приоритет: paid/shipped игнорируются полностью.
// 	if status == "canceled" {
// 		fmt.Print("canceled")
// 		return
// 	}

// 	// Валидируем статус сразу, чтобы дальше логика оставалась плоской.
// 	if status != "new" && status != "done" {
// 		fmt.Print("invalid status")
// 		return
// 	}

// 	// Флаги должны быть строго 0/1.
// 	if (paid != 0 && paid != 1) || (shipped != 0 && shipped != 1) {
// 		fmt.Print("invalid flags")
// 		return
// 	}

// 	// TODO: Реализуйте вывод итогового слова по правилам задачи для валидных status/paid/shipped.
// 	// TODO: Решение должно быть без switch и без циклов, с плоской логикой и ранними выходами (guard clauses).
// 	if status == "new" {
// 		// TODO: Реализуйте правила для статуса new.
// 		fmt.Print("TODO")
// 		return
// 	}

// 	// status == "done"
// 	// TODO: Реализуйте правила для статуса done.
// 	fmt.Print("TODO")
// }


// #_____________________________
package main

import "fmt"

func main() {
	var status string
	var paid, shipped int

	fmt.Scan(&status, &paid, &shipped)

	// Отмена имеет приоритет: paid/shipped игнорируются полностью.
	if status == "canceled" {
		fmt.Print("canceled")
		return
	}

	// Валидируем статус сразу, чтобы дальше логика оставалась плоской.
	if status != "new" && status != "done" {
		fmt.Print("invalid status")
		return
	}

	// Флаги должны быть строго 0/1.
	if (paid != 0 && paid != 1) || (shipped != 0 && shipped != 1) {
		fmt.Print("invalid flags")
		return
	}

	// Дальше — только бизнес-правила.
	if status == "new" {
		if paid == 0 {
			fmt.Print("waiting_payment")
			return
		}
		if shipped == 0 {
			fmt.Print("waiting_shipment")
			return
		}
		fmt.Print("in_transit")
		return
	}

	// status == "done"
	if paid == 0 || shipped == 0 {
		fmt.Print("invalid state")
		return
	}
	fmt.Print("completed")
}
