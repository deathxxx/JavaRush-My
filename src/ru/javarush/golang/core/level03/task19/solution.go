// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	var aStr, bStr string
// 	_, err := fmt.Scan(&aStr, &bStr)
// 	if err != nil {
// 		// TODO: Выведите "ошибка ввода" и завершите программу.
// 		fmt.Print("REPLACE_ME")
// 		return
// 	}

// 	a, err := strconv.Atoi(aStr)

// 	// Внимание: здесь намеренно сделана неполная/неправильная обработка ошибок.
// 	// TODO: Сделайте независимую проверку ошибки парсинга первого числа сразу после strconv.Atoi(aStr).
// 	b, err := strconv.Atoi(bStr)
// 	if err != nil {
// 		// TODO: Сделайте независимую проверку ошибки парсинга второго числа сразу после strconv.Atoi(bStr).
// 		// TODO: При ошибках парсинга выводите точные сообщения и завершайте программу.
// 		fmt.Print("REPLACE_ME")
// 		return
// 	}

// 	if b == 0 {
// 		// TODO: Выведите "деление на ноль" и завершите программу (не выполняйте деление).
// 		fmt.Print("REPLACE_ME")
// 		return
// 	}

// 	// TODO: Убедитесь, что при любой ошибке деление не выполняется и нет лишнего вывода.
// 	fmt.Print(a / b)
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	// Последовательность строго по шагам: Scan -> Atoi(a) -> Atoi(b) -> b==0 -> a/b. 

	var aStr, bStr string
	_, err := fmt.Scan(&aStr, &bStr)
	if err != nil {
		fmt.Print("ошибка ввода")
		return
	}

	a, err := strconv.Atoi(aStr)
	if err != nil {
		fmt.Print("ошибка первого числа")
		return
	}

	b, err := strconv.Atoi(bStr)
	if err != nil {
		fmt.Print("ошибка второго числа")
		return
	}

	if b == 0 {
		fmt.Print("деление на ноль")
		return
	}

	fmt.Print(a / b)
}
