// package main

// import "fmt"

// func main() {
// 	var totalUnits, partsCount int
// 	fmt.Scan(&totalUnits, &partsCount)

// 	integerQuotient := totalUnits / partsCount

// 	// TODO: Исправьте вычисление дробного частного: сейчас дробная часть теряется из-за целочисленного деления.
// 	floatQuotient := float64(totalUnits / partsCount)

// 	fmt.Println(integerQuotient)
// 	fmt.Println(floatQuotient)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var totalUnits, partsCount int
	fmt.Scan(&totalUnits, &partsCount)

	integerQuotient := totalUnits / partsCount

	// Важно: приводим к float64 ДО деления, иначе дробная часть потеряется.
	floatQuotient := float64(totalUnits) / float64(partsCount)

	fmt.Println(integerQuotient)
	fmt.Println(floatQuotient)
}
