// package main

// import "fmt"

// func main() {
// 	var topFloor int
// 	fmt.Scan(&topFloor)

// 	if topFloor < 1 {
// 		return
// 	}

// 	// TODO: Настройте границы цикла так, чтобы обходить этажи от 1 до topFloor включительно.
// 	for floor := 0; floor < topFloor; floor++ {
// 		// TODO: Выведите текущий этаж в отдельной строке с помощью fmt.Println.
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var topFloor int
	fmt.Scan(&topFloor)

	// Если меньше 1 — не печатаем вообще ничего.
	if topFloor < 1 {
		return
	}

	// Классический for (init; cond; post) + floor++ по требованиям.
	for floor := 1; floor <= topFloor; floor++ {
		fmt.Println(floor)
	}
}
