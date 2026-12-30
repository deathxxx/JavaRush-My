// package main

// import "fmt"

// // isPrime возвращает true, если n — простое число.
// func isPrime(n int) bool {
// 	// По условию все n <= 1 (включая отрицательные) — не простые.
// 	if n <= 1 {
// 		return false
// 	}

// 	// TODO: Реализуйте проверку простоты числа по условию задачи (поиск делителей циклом for до i*i <= n).

// 	// Временная реализация: считает все числа > 1 простыми (это намеренно неверно).
// 	return true
// }

// func main() {
// 	var candidateNumber int
// 	fmt.Scan(&candidateNumber)

// 	if isPrime(candidateNumber) {
// 		fmt.Print("YES")
// 	} else {
// 		fmt.Print("NO")
// 	}
// }


// #_____________________________
package main

import "fmt"

// isPrime возвращает true, если n — простое число.
func isPrime(n int) bool {
	// По условию все n <= 1 (включая отрицательные) — не простые.
	if n <= 1 {
		return false
	}

	// Проверяем делители до i*i <= n (без sqrt и пакета math).
	for i := 2; i*i <= n; i++ {
		if n%i == 0 {
			return false
		}
	}

	return true
}

func main() {
	var candidateNumber int
	fmt.Scan(&candidateNumber)

	if isPrime(candidateNumber) {
		fmt.Print("YES")
	} else {
		fmt.Print("NO")
	}
}
