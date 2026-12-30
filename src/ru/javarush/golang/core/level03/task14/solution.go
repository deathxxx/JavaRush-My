// package main

// import "fmt"

// func main() {
// 	var op string
// 	var a, b int

// 	fmt.Scan(&op, &a, &b)

// 	// TODO: проверьте, что op — одна из команд: add, sub, mul, div.
// 	// TODO: если команда неизвестна, выведите "unknown op" и завершите работу (return) ДО вычислений.

// 	// TODO: если op == "div" и b == 0, выведите "division by zero" и завершите работу (return) ДО вычислений.

// 	var res int

// 	if op == "add" {
// 		res = a + b
// 	}

// 	// TODO: реализуйте остальные операции (sub, mul, div) через отдельные if (без switch и без циклов).

// 	fmt.Print(res)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var op string
	var a, b int

	fmt.Scan(&op, &a, &b)

	// Guard: неизвестная команда — сразу выходим, дальше ничего не считаем.
	if op != "add" && op != "sub" && op != "mul" && op != "div" {
		fmt.Print("unknown op")
		return
	}

	// Guard: деление на ноль.
	if op == "div" && b == 0 {
		fmt.Print("division by zero")
		return
	}

	// После guard-ов логика линейная: просто считаем и печатаем.
	var res int
	if op == "add" {
		res = a + b
	}
	if op == "sub" {
		res = a - b
	}
	if op == "mul" {
		res = a * b
	}
	if op == "div" {
		res = a / b
	}

	fmt.Print(res)
}
