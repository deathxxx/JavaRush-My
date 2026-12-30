// package main

// import "fmt"

// func main() {
// 	var a, denom, limit int
// 	fmt.Scan(&a, &denom, &limit)

// 	// TODO: Сформируйте единое логическое условие с && так, чтобы деление выполнялось только при denom != 0,
// 	// TODO: а результат целочисленного деления сравнивался с limit (с обязательными скобками вокруг сравнения).
// 	if denom != 0 && (a < limit) {
// 		fmt.Print("OK")
// 	} else {
// 		fmt.Print("FAIL")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var a, denom, limit int
	fmt.Scan(&a, &denom, &limit)

	// Важно: short-circuit у && гарантирует, что a/denom не вычислится при denom == 0.
	if denom != 0 && (a/denom < limit) {
		fmt.Print("OK")
	} else {
		fmt.Print("FAIL")
	}
}
