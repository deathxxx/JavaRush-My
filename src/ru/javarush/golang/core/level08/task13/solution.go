// package main

// import "fmt"

// func main() {
// 	var n int
// 	fmt.Scan(&n)

// 	mask := uint(0)
// 	// TODO: Вычислите маску включения ровно одного бита по номеру n (0..15) с помощью битового сдвига (тип результата должен быть uint).

// 	fmt.Printf("%d %016b", mask, mask)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var n int
	fmt.Scan(&n)

	// Включаем ровно один бит по номеру n (0..15).
	mask := uint(1) << uint(n)

	// Десятичное значение и двоичный вид ровно на 16 бит с ведущими нулями.
	fmt.Printf("%d %016b", mask, mask)
}
