// package main

// import "fmt"

// func main() {
// 	var from, to int
// 	fmt.Scan(&from, &to)

// 	if from > to {
// 		// TODO: Если границы введены в обратном порядке, поменяйте значения from и to местами
// 		// TODO: Используйте множественное присваивание и оператор "=", чтобы не создать новые переменные (без shadowing)
// 	}

// 	fmt.Printf("range: %d..%d\n", from, to)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var from, to int
	fmt.Scan(&from, &to)

	// Делаем границы "дружелюбными": всегда from <= to.
	if from > to {
		from, to = to, from // важно: =, чтобы не сделать shadowing через :=
	}

	fmt.Printf("range: %d..%d\n", from, to)
}
