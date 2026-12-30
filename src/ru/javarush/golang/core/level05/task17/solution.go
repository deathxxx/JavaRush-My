// package main

// import "fmt"

// func main() {
// 	var operationsCount int
// 	fmt.Scan(&operationsCount)

// 	totalSum := 0

// 	for i := 0; i < operationsCount; i++ {
// 		var op int
// 		fmt.Scan(&op)

// 		// TODO: Добавьте op к totalSum (накапливайте сумму операций без хранения списка).
// 		// TODO: Убедитесь, что отрицательные значения учитываются корректно.
// 	}

// 	fmt.Println(totalSum)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var operationsCount int
	fmt.Scan(&operationsCount)

	totalSum := 0 // копим сумму на лету, список операций не храним

	for i := 0; i < operationsCount; i++ { // ровно operationsCount операций
		var op int
		fmt.Scan(&op)
		totalSum += op // op может быть отрицательным — это нормально
	}

	fmt.Println(totalSum) // выводим только итог
}
