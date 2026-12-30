// package main

// import "fmt"

// func main() {
// 	var repeatCount int
// 	var message string

// 	fmt.Scan(&repeatCount, &message)

// 	if repeatCount <= 0 {
// 		return
// 	}

// 	// TODO: Выведите repeatCount строк в строгом формате "k: message", где k нумеруется от 1 до repeatCount включительно.
// 	// TODO: Используйте классический цикл for (init; cond; post) и печать построчно через fmt.Println.
// 	// TODO: При выводе не должно быть лишних пробелов/символов (пример строки: "3: hello").
// }


// #_____________________________
package main

import "fmt"

func main() {
	var repeatCount int
	var message string

	fmt.Scan(&repeatCount, &message)

	for i := 1; i <= repeatCount; i++ {
		// Собираем строку вручную, чтобы получить ровно "k: message" без лишних пробелов.
		fmt.Println(fmt.Sprint(i) + ": " + message)
	}
}
