// package main

// import "fmt"

// func main() {
// 	var (
// 		x        int
// 		sum      int
// 		max      int
// 		posCount int
// 		hasAny   bool
// 	)

// 	for {
// 		if _, err := fmt.Scan(&x); err != nil {
// 			break
// 		}

// 		sum += x

// 		// TODO: Увеличивать счётчик только для чисел, которые строго больше 0 (x > 0).
// 		if x >= 0 {
// 			posCount++
// 		}

// 		// TODO: Реализовать корректное вычисление максимума, включая случай,
// 		// когда все числа отрицательные (нельзя полагаться на max=0).
// 		if x > max {
// 			max = x
// 		}

// 		hasAny = true
// 	}

// 	if !hasAny {
// 		fmt.Println(0)
// 		fmt.Println(0)
// 		fmt.Println(0)
// 		return
// 	}

// 	fmt.Println(sum)
// 	fmt.Println(max)
// 	fmt.Println(posCount)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var (
		x        int
		sum      int
		max      int
		posCount int
		hasAny   bool
	)

	for {
		if _, err := fmt.Scan(&x); err != nil {
			break // EOF или любая ошибка чтения завершает поток
		}

		sum += x
		if x > 0 {
			posCount++
		}

		// Максимум корректно и при всех отрицательных, и при первом числе
		if !hasAny || x > max {
			max = x
		}
		hasAny = true
	}

	// Пустой ввод: по условию печатаем три нуля
	if !hasAny {
		fmt.Println(0)
		fmt.Println(0)
		fmt.Println(0)
		return
	}

	fmt.Println(sum)
	fmt.Println(max)
	fmt.Println(posCount)
}
