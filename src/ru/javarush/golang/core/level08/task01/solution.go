// package main

// import "fmt"

// // В этой задаче важно увидеть разницу между typed и untyped константами
// // через печать значения и реального типа.

// // Одиночный const (по требованиям)
// const n = 5

// // const-блок (по требованиям)
// const (
// 	f = 1.25
// 	s = "go"
// 	b = true
// 	r = 'A'
// )

// // typed-константы с явным типом (по требованиям)
// const (
// 	typedN int    = 5
// 	typedS string = "go"
// )

// func main() {
// 	// TODO: Выведите ровно 7 строк — по одной на каждую константу: n, f, s, b, r, typedN, typedS.
// 	// TODO: Формат каждой строки: имя=<значение> type=<тип>.
// 	// TODO: Для печати используйте fmt.Printf так, чтобы значение выводилось через %v, а тип — через %T.
// 	// TODO: Обратите внимание на r: в выводе значение должно получиться числом, а тип — int32.

// 	// Сейчас вывод намеренно неполный и в неверном формате.
// 	fmt.Printf("n=%v\n", n)
// 	fmt.Printf("f=%v\n", f)
// 	fmt.Printf("s=%v\n", s)
// 	fmt.Printf("b=%v\n", b)
// 	fmt.Printf("r=%q\n", r)
// 	fmt.Printf("typedN=%v\n", typedN)
// 	fmt.Printf("typedS=%v\n", typedS)
// }


// #_____________________________
package main

import "fmt"

// Задача про typed vs untyped константы: %T покажет "дефолтный" тип для untyped.
const n = 5 // одиночный const (по требованиям)

const (
	// const-блок (по требованиям)
	f = 1.25
	s = "go"
	b = true
	r = 'A' // rune-константа; при передаче в interface{} становится int32
)

const (
	// typed-константы с явным типом (по требованиям)
	typedN int    = 5
	typedS string = "go"
)

func main() {
	// Ровно 7 строк, каждая через fmt.Printf: value=%v, type=%T (по требованиям)
	fmt.Printf("n=%v type=%T\n", n, n)
	fmt.Printf("f=%v type=%T\n", f, f)
	fmt.Printf("s=%v type=%T\n", s, s)
	fmt.Printf("b=%v type=%T\n", b, b)

	// Для r %v печатает число (65), а %T покажет int32
	fmt.Printf("r=%v type=%T\n", r, r)

	fmt.Printf("typedN=%v type=%T\n", typedN, typedN)
	fmt.Printf("typedS=%v type=%T\n", typedS, typedS)
}
