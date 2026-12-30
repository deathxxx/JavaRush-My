// package main

// import "fmt"

// func main() {
// 	// TODO: Задайте входные данные (distanceKm, timeHours, pricePerKm) как float64 и нужными значениями.
// 	distanceKm := 0.0
// 	timeHours := 0.0
// 	pricePerKm := 0.0

// 	// TODO: Вычислите total по формуле из условия задачи.


// 	// TODO: Вычислите speed по формуле из условия задачи.


// 	// TODO: Соберите заголовок отчёта из двух частей через += (нельзя задавать одной строковой константой).


// 	fmt.Println(reportTitle)
// 	fmt.Printf("total=%v\n", total)
// 	fmt.Printf("speed=%v\n", speed)
// }


// #_____________________________
package main

import "fmt"

func main() {
	distanceKm := 12.5
	timeHours := 0.5
	pricePerKm := 30.0

	total := distanceKm * pricePerKm
	speed := distanceKm / timeHours

	// Заголовок собираем из двух частей через += (нельзя одной константой).
	reportTitle := "Trip "
	reportTitle += "report"

	fmt.Println(reportTitle)
	fmt.Printf("total=%v\n", total)
	fmt.Printf("speed=%v\n", speed)
}
