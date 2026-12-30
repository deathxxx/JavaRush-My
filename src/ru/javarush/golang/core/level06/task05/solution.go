// package main

// import "fmt"

// func main() {
// 	var a, b int
// 	fmt.Scan(&a, &b)

// 	// TODO: Вычислите sum, diff и prod для целых чисел a и b с помощью операторов +, -, *.
// 	sum := 0
// 	diff := 0
// 	prod := 0

// 	fmt.Printf("sum=%d\n", sum)
// 	fmt.Printf("diff=%d\n", diff)
// 	fmt.Printf("prod=%d\n", prod)

// 	// TODO: Выведите div и mod в строгом формате.
// 	// TODO: Если b == 0, нельзя выполнять a/b и a%b — нужно вывести div=undefined и mod=undefined.
// 	// TODO: Если b != 0, нужно вывести целочисленные результаты a/b и a%b.
// 	fmt.Print("div=undefined\n")
// 	fmt.Print("mod=undefined\n")
// }


// #_____________________________
package main

import "fmt"

func main() {
	var a, b int
	fmt.Scan(&a, &b)

	sum := a + b
	diff := a - b
	prod := a * b

	fmt.Printf("sum=%d\n", sum)
	fmt.Printf("diff=%d\n", diff)
	fmt.Printf("prod=%d\n", prod)

	// Делить на 0 и брать остаток по модулю 0 нельзя.
	if b == 0 {
		fmt.Print("div=undefined\n")
		fmt.Print("mod=undefined\n")
		return
	}

	div := a / b
	mod := a % b

	fmt.Printf("div=%d\n", div)
	fmt.Printf("mod=%d\n", mod)
}
