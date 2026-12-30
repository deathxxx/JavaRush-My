// package main

// import (
// 	"fmt"
// 	"math"
// )

// func main() {
// 	msg := "Hello, Gopher"
// 	tmp := 123

// 	fmt.Prinln(msg)

// }


// #_____________________________
package main

import "fmt" // Убрали лишний импорт (math): иначе компилятор ругается на "imported and not used".

func main() {
	msg := "Hello, Gopher"
	tmp := 123

	_ = tmp // Переменная tmp была неиспользуемой: "используем" её через blank identifier, чтобы сборка проходила.

	fmt.Println(msg)       // Исправили опечатку: fmt.Prinln -> fmt.Println (печать + перевод строки) 
	fmt.Println("Build OK") // Добавили вторую строку, чтобы вывод был ровно из двух строк по условию.
}
