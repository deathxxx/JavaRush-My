// package main

// import "fmt"

// func main() {
// 	var t int
// 	fmt.Scan(&t)

// 	// TODO: Реализуйте корректный вывод статуса по значению t (меньше / равно / больше нуля).
// 	// Используйте цепочку if / else if / else и сравнения t с 0.
// 	if t < 0 {
// 		// TODO: Выведите правильное слово для случая t < 0.
// 		fmt.Println("ZERO")
// 	} else if t == 0 {
// 		// TODO: Выведите правильное слово для случая t == 0.
// 		fmt.Println("HEAT")
// 	} else {
// 		// TODO: Выведите правильное слово для случая t > 0.
// 		fmt.Println("FREEZE")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var t int
	fmt.Scan(&t)

	// Цепочка if/else if/else: ровно одна ветка для t относительно нуля.
	if t < 0 {
		fmt.Println("FREEZE")
	} else if t == 0 {
		fmt.Println("ZERO")
	} else {
		fmt.Println("HEAT")
	}
}
