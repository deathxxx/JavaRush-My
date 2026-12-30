// package main

// import "fmt"

// func main() {
// 	var currentTemperature int
// 	fmt.Scan(&currentTemperature)

// 	// TODO: Вычислите isFreezing через сравнение currentTemperature с 0 (без if/else и без && || !).
// 	isFreezing := false

// 	// TODO: Вычислите isBoiling через сравнение currentTemperature со 100 (без if/else и без && || !).
// 	isBoiling := false

// 	// TODO: Вычислите isComfortLow через сравнение currentTemperature с 18 (без if/else и без && || !).
// 	isComfortLow := false

// 	// TODO: Вычислите isComfortHigh через сравнение currentTemperature с 26 (без if/else и без && || !).
// 	isComfortHigh := false

// 	// TODO: Проверьте, что выводите ровно 4 значения, через один пробел, в нужном порядке.
// 	fmt.Printf("%t %t %t %t", isFreezing, isBoiling, isComfortLow, isComfortHigh)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var currentTemperature int
	fmt.Scan(&currentTemperature)

	// Все сигналы считаем только сравнениями (без if/else и без && || !)
	isFreezing := currentTemperature < 0
	isBoiling := currentTemperature >= 100
	isComfortLow := currentTemperature >= 18
	isComfortHigh := currentTemperature <= 26

	// Ровно 4 значения в нужном порядке, через один пробел
	fmt.Printf("%t %t %t %t", isFreezing, isBoiling, isComfortLow, isComfortHigh)
}
