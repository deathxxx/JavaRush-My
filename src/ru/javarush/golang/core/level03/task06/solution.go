// package main

// import "fmt"

// func main() {
// 	var price, paid int
// 	fmt.Scan(&price, &paid)

// 	if paid < price {
// 		diff := 0
// 		// TODO: Вычислите, сколько денег не хватает (неотрицательная разница) и сохраните в diff.
// 		fmt.Printf("NEED %d", diff)
// 	} else {
// 		diff := 0
// 		// TODO: Вычислите, какую сдачу нужно выдать (неотрицательная разница) и сохраните в diff.
// 		fmt.Printf("CHANGE %d", diff)
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var price, paid int
	fmt.Scan(&price, &paid)

	// В зависимости от суммы считаем, сколько не хватает или какую сдачу выдать.
	if paid < price {
		diff := price - paid
		fmt.Printf("NEED %d", diff)
	} else {
		diff := paid - price
		fmt.Printf("CHANGE %d", diff)
	}
}
