// package main

// import "fmt"

// // minMax3 возвращает сначала минимум, затем максимум из трёх чисел.
// func minMax3(a, b, c int) (int, int) {
// 	// TODO: Реализуйте поиск минимума и максимума среди a, b, c.
// 	// TODO: Используйте только сравнения (<, >) и ветвления if/else (без циклов, массивов и слайсов).
// 	// TODO: Важно: сначала верните min, затем max (порядок результатов важен).

// 	// Временная заглушка: возвращает значения, которые не являются корректными для общего случая.
// 	return a, a
// }

// func main() {
// 	var measureA, measureB, measureC int
// 	fmt.Scan(&measureA, &measureB, &measureC)

// 	mn, mx := minMax3(measureA, measureB, measureC)

// 	fmt.Printf("min=%d\n", mn)
// 	fmt.Printf("max=%d\n", mx)
// }


// #_____________________________
package main

import "fmt"

// minMax3 возвращает сначала минимум, затем максимум из трёх чисел.
// По требованию: только сравнения и if/else, без циклов/массивов/слайсов.
func minMax3(a, b, c int) (int, int) {
	min, max := a, a

	if b < min {
		min = b
	} else if b > max {
		max = b
	}

	if c < min {
		min = c
	} else if c > max {
		max = c
	}

	return min, max
}

func main() {
	var measureA, measureB, measureC int
	fmt.Scan(&measureA, &measureB, &measureC)

	mn, mx := minMax3(measureA, measureB, measureC)

	fmt.Printf("min=%d\n", mn)
	fmt.Printf("max=%d\n", mx)
}
