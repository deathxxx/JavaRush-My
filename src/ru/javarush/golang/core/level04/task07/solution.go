// package main

// import "fmt"

// func main() {
// 	var balance int
// 	var skippedOperations int

// 	for { // бесконечный цикл ввода по требованию
// 		var x int
// 		fmt.Scan(&x)

// 		if x == 0 { // 0 завершает ввод и не учитывается
// 			break
// 		}

// 		suspicious := false
// 		// TODO: Определите, выполняется ли |x| > 1000, и сохраните результат в suspicious (учтите, что -x для минимального int переполняется).

// 		if suspicious {
// 			// TODO: Увеличьте skippedOperations и завершите текущую итерацию через continue.
// 			continue
// 		}

// 		// TODO: Обновите balance для допустимой операции (когда |x| <= 1000).
// 	}

// 	fmt.Printf("%d %d", balance, skippedOperations)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var balance int
	var skippedOperations int

	for { // бесконечный цикл ввода по требованию
		var x int
		fmt.Scan(&x)

		if x == 0 { // 0 завершает ввод и не учитывается
			break
		}

		// |x| > 1000 проверяем сравнением с границами, а не через -x:
		// для минимального int смена знака переполняется и модуль выходит отрицательным.
		if x > 1000 || x < -1000 { // антифрод: подозрительную операцию пропускаем
			skippedOperations++
			continue // важно: не меняем баланс, сразу переходим к следующему вводу
		}

		balance += x // допустимая операция влияет на баланс
	}

	fmt.Printf("%d %d", balance, skippedOperations)
}
