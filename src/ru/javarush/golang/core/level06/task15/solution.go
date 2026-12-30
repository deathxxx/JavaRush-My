// package main

// import "fmt"

// func main() {
// 	var city string
// 	var days int
// 	var perDay int

// 	// Ввод: одно слово + два целых числа.
// 	fmt.Scan(&city, &days, &perDay)

// 	total := 0
// 	// TODO: Посчитайте общую стоимость поездки в переменной total.

// 	// TODO: Выведите ровно одну строку в требуемом формате (через fmt.Printf) и завершите её переводом строки \n.
// 	fmt.Printf("Trip: city=%s days=%d perDay=%d total=%d\n", city, days, perDay, total)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var city string
	var days int
	var perDay int

	// Ввод: одно слово + два целых числа.
	fmt.Scan(&city, &days, &perDay)

	total := days * perDay

	// Важно: одна строка, fmt.Printf, корректные %s/%d и \n в конце.
	fmt.Printf("Trip to %s: %d days, $%d/day, total=$%d\n", city, days, perDay, total)
}
