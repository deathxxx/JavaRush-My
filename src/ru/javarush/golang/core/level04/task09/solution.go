// package main

// import "fmt"

// func main() {
// 	var command string
// 	fmt.Scan(&command)

// 	// TODO: Обойдите строку command циклом range только по индексу (одна переменная в range).
// 	// TODO: На каждой итерации печатайте текущее значение индекса i в отдельной строке через fmt.Println.
// 	// TODO: Убедитесь, что вывод соответствует реальным индексам, которые даёт range по строке в Go.
// 	for i := 0; i < len(command); i++ {
// 		fmt.Println(i)
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var command string
	fmt.Scan(&command)

	// range по строке идёт по UTF-8 рунам, i — индекс байта начала руны
	for i := range command {
		fmt.Println(i)
	}
}
