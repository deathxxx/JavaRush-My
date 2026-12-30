// package main

// import "fmt"

// // Speed — смысловой тип скорости, чтобы не путать с другими int.
// type Speed int

// // Step — именованный шаг скорости.
// // TODO: Сделайте Step константой типа Speed и задайте шаг равным 1.
// const Step = 0

// func main() {
// 	var rawSpeed int
// 	fmt.Scan(&rawSpeed)

// 	// TODO: Явно преобразуйте rawSpeed в Speed и сохраните в s.
// 	var s Speed

// 	// TODO: Посчитайте next как s + Step (в типе Speed).
// 	var next Speed

// 	fmt.Printf("raw=%d type=%T\n", rawSpeed, rawSpeed)
// 	fmt.Printf("s=%d type=%T\n", s, s)
// 	fmt.Printf("next=%d\n", next)
// }


// #_____________________________
package main

import "fmt"

// Speed — смысловой тип скорости, чтобы не путать с другими int.
type Speed int

// Step — именованный шаг скорости (важно: тип Speed, не int).
const Step Speed = 1

func main() {
	var rawSpeed int
	fmt.Scan(&rawSpeed)

	// Явная конверсия int → Speed.
	s := Speed(rawSpeed)

	// Считаем следующее значение строго в типе Speed.
	next := s + Step

	fmt.Printf("raw=%d type=%T\n", rawSpeed, rawSpeed)
	fmt.Printf("s=%d type=%T\n", s, s)
	fmt.Printf("next=%d\n", next)
}
