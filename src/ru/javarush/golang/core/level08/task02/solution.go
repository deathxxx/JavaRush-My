// package main

// import "fmt"

// const add = 0          // TODO: объявите untyped-константу add со значением 5 (без указания типа)
// const addTyped int = 0 // TODO: объявите typed-константу addTyped типа int со значением 5

// func main() {
// 	var x int64
// 	fmt.Scan(&x)

// 	// TODO: посчитайте сумму x + add без явного приведения add
// 	sum1 := x

// 	// TODO: посчитайте сумму x + int64(addTyped) с явным приведением typed-константы к int64
// 	sum2 := x

// 	fmt.Printf("untyped=%d\n", sum1)
// 	fmt.Printf("typed=%d\n", sum2)
// }


// #_____________________________
package main

import "fmt"

const add = 5          // untyped-константа: подстроится под int64 в выражении
const addTyped int = 5 // typed-константа: тип int, нужно явное приведение

func main() {
	var x int64
	fmt.Scan(&x)

	sum1 := x + add               // без конвертации
	sum2 := x + int64(addTyped)   // с явной конвертацией typed-константы

	fmt.Printf("untyped=%d\n", sum1)
	fmt.Printf("typed=%d\n", sum2)
}
