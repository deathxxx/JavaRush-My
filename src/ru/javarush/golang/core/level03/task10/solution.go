// package main

// import "fmt"

// func main() {
// 	// Минимальная структура Go-программы с main и fmt

// 	var ticketStr, vipStr string
// 	fmt.Scan(&ticketStr, &vipStr) // читаем ровно две строки

// 	// Превращаем строки в булевы флаги строго по условию
// 	hasTicket := ticketStr == "yes"
// 	isVIP := vipStr == "yes"

// 	// TODO: Вычислите canEnter по правилу задачи (используйте логическое ИЛИ).
// 	// Сейчас логика намеренно неверная.
// 	canEnter := hasTicket && isVIP

// 	if canEnter {
// 		// TODO: Выведите корректный результат для случая, когда canEnter == true.
// 		fmt.Print("DENY")
// 	} else {
// 		// TODO: Выведите корректный результат для случая, когда canEnter == false.
// 		fmt.Print("DENY")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Минимальная структура Go-программы с main и fmt 

	var ticketStr, vipStr string
	fmt.Scan(&ticketStr, &vipStr) // читаем ровно две строки

	// Превращаем строки в булевы флаги строго по условию
	hasTicket := ticketStr == "yes"
	isVIP := vipStr == "yes"

	// Вход: билет ИЛИ VIP
	canEnter := hasTicket || isVIP

	if canEnter {
		fmt.Print("ENTER")
	} else {
		fmt.Print("DENY")
	}
}
