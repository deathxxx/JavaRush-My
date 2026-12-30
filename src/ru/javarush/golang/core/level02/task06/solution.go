// package main

// import "fmt"

// func main() {
// 	var wordFirst string = ""  // TODO: Присвойте значение по условию
// 	var wordSecond string = "" // TODO: Присвойте значение по условию
// 	var wordThird string = ""  // TODO: Присвойте значение по условию

// 	_ = wordSecond
// 	_ = wordThird

// 	sentence := wordFirst // TODO: Соберите итоговую строку конкатенацией через + с явными пробелами " "

// 	fmt.Println(sentence)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var wordFirst string = "Go"
	var wordSecond string = "is"
	var wordThird string = "fun"

	// Пробелы добавляем явно строкой " ", как требует условие.
	sentence := wordFirst + " " + wordSecond + " " + wordThird

	fmt.Println(sentence)
}
