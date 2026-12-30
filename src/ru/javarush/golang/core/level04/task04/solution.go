// package main

// import "fmt"

// func main() {
// 	var frameWidth, frameHeight int
// 	fmt.Scan(&frameWidth, &frameHeight)

// 	// Два вложенных классических цикла: строки (row) и столбцы (col).
// 	for row := 0; row < frameHeight; row++ {
// 		for col := 0; col < frameWidth; col++ {
// 			// TODO: Реализуйте выбор символа по позиции (row, col):
// 			// TODO: на границе печатайте '#', внутри печатайте '.'
// 			fmt.Print(".")
// 		}
// 		// Перевод строки отдельным вызовом после завершения строки.
// 		fmt.Println()
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var frameWidth, frameHeight int
	fmt.Scan(&frameWidth, &frameHeight)

	// Два вложенных классических цикла: строки (row) и столбцы (col).
	for row := 0; row < frameHeight; row++ {
		for col := 0; col < frameWidth; col++ {
			// На границе рисуем '#', внутри — '.'.
			if row == 0 || row == frameHeight-1 || col == 0 || col == frameWidth-1 {
				fmt.Print("#")
			} else {
				fmt.Print(".")
			}
		}
		// Перевод строки отдельным вызовом после завершения строки.
		fmt.Println()
	}
}
