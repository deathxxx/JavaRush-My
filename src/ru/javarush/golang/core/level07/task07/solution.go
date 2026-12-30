// package main

// import "fmt"

// func main() {
// 	var firstMeasure float64
// 	var secondMeasure float64
// 	var thirdMeasure float64

// 	fmt.Scan(&firstMeasure, &secondMeasure, &thirdMeasure)

// 	var average float64 = 0
// 	// TODO: Вычислите среднее значение трёх измерений по формуле из условия.

// 	fmt.Printf("avg=%.2f\n", average)
// 	fmt.Printf("avg=%.17f\n", average)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var firstMeasure float64
	var secondMeasure float64
	var thirdMeasure float64

	fmt.Scan(&firstMeasure, &secondMeasure, &thirdMeasure)

	// Среднее считаем строго по формуле из условия (важно для автопроверки).
	var average float64 = (firstMeasure + secondMeasure + thirdMeasure) / 3

	// "Красивое" среднее для UI (2 знака после точки).
	fmt.Printf("avg=%.2f\n", average)
	// Диагностика точности float64 (показываем "хвост" для отладки).
	fmt.Printf("avg=%.17f\n", average)
}
