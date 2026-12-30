// package main

// import "fmt"

// func main() {
// 	var x, y, z float64
// 	fmt.Scan(&x, &y, &z)

// 	// TODO: Найдите минимальное из трёх значений x, y, z (тип float64) только через if/else
// 	minVal := x

// 	// TODO: Найдите максимальное из трёх значений x, y, z (тип float64) только через if/else
// 	maxVal := x

// 	avg := (x + y + z) / 3

// 	// TODO: Вычислите stable по правилу: (maxVal - minVal) <= 1.0.
// 	stable := false

// 	fmt.Printf("min=%v\n", minVal)
// 	fmt.Printf("max=%v\n", maxVal)
// 	fmt.Printf("avg=%v\n", avg)
// 	fmt.Printf("stable=%v\n", stable)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var x, y, z float64
	fmt.Scan(&x, &y, &z)

	// minVal и maxVal считаем только через if/else
	minVal := x
	if y < minVal {
		minVal = y
	}
	if z < minVal {
		minVal = z
	}

	maxVal := x
	if y > maxVal {
		maxVal = y
	}
	if z > maxVal {
		maxVal = z
	}

	avg := (x + y + z) / 3

	// stable: (max - min) <= 1.0
	stable := (maxVal - minVal) <= 1.0

	fmt.Printf("min=%v\n", minVal)
	fmt.Printf("max=%v\n", maxVal)
	fmt.Printf("avg=%v\n", avg)
	fmt.Printf("stable=%v\n", stable)
}
