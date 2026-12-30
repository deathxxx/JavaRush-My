// package main

// import "fmt"

// func main() {
// 	var currentValue int
// 	fmt.Scan(&currentValue)

// 	doublingsCount := 0

// 	// TODO: Реализуйте цикл for в форме "как while" (без init/post).
// 	// TODO: В цикле удваивайте currentValue, пока он строго меньше 1000, и увеличивайте doublingsCount на 1 на каждом шаге.
// 	// TODO: Обеспечьте гарантированное завершение программы для любых целых входных данных (в том числе currentValue <= 0).
// 	for currentValue < 1000 && doublingsCount < 1 {
// 		currentValue *= 2
// 		doublingsCount++
// 	}

// 	fmt.Printf("%d %d", currentValue, doublingsCount)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var currentValue int
	fmt.Scan(&currentValue)

	doublingsCount := 0

	// Для currentValue <= 0 удвоение никогда не приблизит к 1000,
	// поэтому цикл запускаем только для положительных значений.
	for currentValue > 0 && currentValue < 1000 {
		currentValue *= 2
		doublingsCount++
	}

	fmt.Printf("%d %d", currentValue, doublingsCount)
}
