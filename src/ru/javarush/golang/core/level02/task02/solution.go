// package main

// import "fmt"

// func main() {
// 	// TODO: Задайте значения candies и kids (тип int) напрямую в коде так,
// 	// чтобы итоговый вывод программы был строго: 3 2.
// 	// TODO: Убедитесь, что kids != 0.
// 	var candies int = 0
// 	var kids int = 1

// 	// TODO: Вычислите eachCandies с помощью целочисленного деления candies / kids.
// 	eachCandies := 0
// 	// TODO: Вычислите leftCandies с помощью остатка от деления candies % kids.
// 	leftCandies := 0

// 	fmt.Println(eachCandies, leftCandies)
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Подобраны значения, чтобы результат был строго: 3 2
	var candies int = 17
	var kids int = 5

	// Целочисленное деление: сколько конфет получит каждый ребёнок
	eachCandies := candies / kids
	// Остаток от деления: сколько конфет останется
	leftCandies := candies % kids

	fmt.Println(eachCandies, leftCandies)
}
