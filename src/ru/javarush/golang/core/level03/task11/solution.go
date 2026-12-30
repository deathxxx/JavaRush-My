// package main

// import "fmt"

// func main() {
// 	var role string
// 	var bannedStr string

// 	// По условию читаем ровно два значения через fmt.Scan
// 	fmt.Scan(&role, &bannedStr)

// 	isBanned := false
// 	isAdmin := false
// 	isEditor := false

// 	// TODO: Вычислите булевые флаги isBanned, isAdmin, isEditor по входным строкам (через сравнение строк).
// 	// TODO: Соберите итоговое логическое условие для права редактирования, используя !, &&, ||.
// 	// TODO: Явно поставьте скобки вокруг части с ||, чтобы приоритет читался однозначно.

// 	canEdit := false

// 	// Один if/else без вложенности
// 	if canEdit {
// 		fmt.Print("EDIT")
// 	} else {
// 		fmt.Print("READONLY")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var role string
	var bannedStr string

	// По условию читаем ровно два значения через fmt.Scan
	fmt.Scan(&role, &bannedStr)

	isBanned := bannedStr == "yes"
	isAdmin := role == "admin"
	isEditor := role == "editor"

	// Важно: часть с || явно в скобках, чтобы приоритет читался однозначно
	if (!isBanned) && (isAdmin || isEditor) {
		fmt.Print("EDIT")
	} else {
		fmt.Print("READONLY")
	}
}
