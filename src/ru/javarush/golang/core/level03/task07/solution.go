// package main

// import "fmt"

// func main() {
// 	var age int
// 	var studentFlag int

// 	fmt.Scan(&age, &studentFlag)

// 	if age < 0 {
// 		fmt.Print("INVALID AGE")
// 		return
// 	}

// 	// TODO: Реализуйте выбор категории билета по правилам из условия.
// 	// TODO: Добавьте ветку для CHILD (возраст меньше 18).
// 	// TODO: Для возраста 18 и больше добавьте вложенный if по studentFlag (скидка для студента).
// 	// TODO: В ветвлениях используйте только сравнения (==, <, >=), без &&, ||, !.
// 	fmt.Print("ADULT")
// }


// #_____________________________
package main

import "fmt"

func main() {
	var age int
	var studentFlag int

	fmt.Scan(&age, &studentFlag)

	if age < 0 {
		fmt.Print("INVALID AGE")
	} else if age < 18 {
		fmt.Print("CHILD")
	} else {
		// Для взрослых: студент получает скидку
		if studentFlag == 1 {
			fmt.Print("ADULT DISCOUNT")
		} else {
			fmt.Print("ADULT")
		}
	}
}
