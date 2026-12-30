// package main

// import "fmt"

// func main() {
// 	var packageCode int
// 	fmt.Scan(&packageCode)

// 	digitsSum := 0

// 	for packageCode > 0 {
// 		// TODO: Реализуйте вычисление суммы цифр числа.
// 		// TODO: На каждой итерации нужно получить последнюю цифру (packageCode % 10) и добавить её в digitsSum.
// 		// TODO: Затем нужно уменьшить packageCode (packageCode /= 10), чтобы перейти к следующей цифре.
// 		// TODO: Уберите break после того, как реализуете корректное обновление packageCode, иначе цикл выполнится только один раз.
// 		break
// 	}

// 	fmt.Print(digitsSum)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var packageCode int
	fmt.Scan(&packageCode)

	digitsSum := 0

	// Условный for как while: крутимся, пока в числе остались цифры.
	for packageCode > 0 {
		lastDigit := packageCode % 10
		digitsSum += lastDigit

		// "Сбрасываем" последнюю цифру.
		packageCode /= 10
	}

	fmt.Print(digitsSum)
}
