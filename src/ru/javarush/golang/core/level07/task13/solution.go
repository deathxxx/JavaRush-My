// package main

// import "fmt"

// func main() {
// 	var shortCount int
// 	var longCount int64

// 	fmt.Scan(&shortCount, &longCount)

// 	var sum int64
// 	// TODO: Посчитайте сумму в int64, явно приведя shortCount (int) к int64 перед сложением.

// 	fmt.Println(sum)
// 	fmt.Printf("%T\n", sum)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var shortCount int
	var longCount int64

	fmt.Scan(&shortCount, &longCount)

	// Явно приводим int к int64 перед сложением (int + int64 напрямую нельзя)
	var sum int64 = int64(shortCount) + longCount

	fmt.Println(sum)
	fmt.Printf("%T\n", sum)
}
