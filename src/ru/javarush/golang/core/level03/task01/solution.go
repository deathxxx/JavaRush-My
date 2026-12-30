// package main

// import "fmt"

// func main() {
// 	var firstBid, secondBid int
// 	fmt.Scan(&firstBid, &secondBid)

// 	var isEqualBid bool
// 	// TODO: Вычислите, равны ли ставки (firstBid и secondBid), и сохраните результат в isEqualBid без if/else и циклов.

// 	var isFirstHigher bool
// 	// TODO: Вычислите, больше ли первая ставка второй (firstBid и secondBid), и сохраните результат в isFirstHigher без if/else и циклов.

// 	fmt.Println(isEqualBid, isFirstHigher)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var firstBid, secondBid int
	fmt.Scan(&firstBid, &secondBid)

	// По условию без ветвлений: только сравнения
	var isEqualBid bool = firstBid == secondBid
	var isFirstHigher bool = firstBid > secondBid

	fmt.Println(isEqualBid, isFirstHigher)
}
