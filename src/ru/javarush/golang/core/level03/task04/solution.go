// package main

// import "fmt"

// func main() {
// 	var login string
// 	var minLen, maxLen int

// 	// Ввод: строка логина и две границы длины.
// 	fmt.Scan(&login, &minLen, &maxLen)

// 	// Длина логина считаем в байтах (как требует условие).
// 	loginLen := len(login)

// 	// TODO: Посчитайте isTooShort, isTooLong и isExactMin через прямые сравнения loginLen с minLen/maxLen
// 	isTooShort := false
// 	isTooLong := false
// 	isExactMin := false

// 	// Вывод: три bool в одной строке через пробел.
// 	fmt.Printf("%v %v %v", isTooShort, isTooLong, isExactMin)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var login string
	var minLen, maxLen int

	// Ввод: строка логина и две границы длины.
	fmt.Scan(&login, &minLen, &maxLen)

	// Длина логина считаем в байтах (как требует условие).
	loginLen := len(login)

	// Все результаты — прямыми сравнениями, без if/циклов и без &&/||/!.
	isTooShort := loginLen < minLen
	isTooLong := loginLen > maxLen
	isExactMin := loginLen == minLen

	// Вывод: три bool в одной строке через пробел.
	fmt.Printf("%v %v %v", isTooShort, isTooLong, isExactMin)
}
