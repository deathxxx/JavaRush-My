// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	var ageStr string
// 	fmt.Scan(&ageStr)

// 	// Парсим возраст строго через if с инициализатором: age и err живут только внутри этого if/else.
// 	if age, err := strconv.Atoi(ageStr); err != nil {
// 		fmt.Print("INVALID")
// 	} else {
// 		// После успешного парсинга отдельно проверяем невалидный диапазон.
// 		if age < 0 {
// 			fmt.Print("INVALID")
// 			return
// 		}

// 		// TODO: Реализуйте определение категории возраста по условиям задачи.
// 		// TODO: Используйте цепочку else if и выводите ровно одно слово: FREE, CHILD или ADULT.
// 		// В текущем шаблоне все валидные возраста считаются ADULT (это намеренно неполная логика).
// 		fmt.Print("ADULT")
// 	}
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	var ageStr string
	fmt.Scan(&ageStr)

	// Парсим возраст строго через if с инициализатором: age и err живут только внутри этого if/else.
	if age, err := strconv.Atoi(ageStr); err != nil {
		fmt.Print("INVALID")
	} else {
		// После успешного парсинга отдельно проверяем невалидный диапазон.
		if age < 0 {
			fmt.Print("INVALID")
		} else if age < 7 {
			fmt.Print("FREE")
		} else if age < 18 {
			fmt.Print("CHILD")
		} else {
			fmt.Print("ADULT")
		}
	}
}
