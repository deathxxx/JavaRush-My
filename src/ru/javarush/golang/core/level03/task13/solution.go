// package main

// import "fmt"

// func main() {
// 	var age, hasID int
// 	fmt.Scan(&age, &hasID)

// 	// TODO: Проверьте корректность возраста по условию задачи.
// 	// TODO: Если возраст некорректный — выведите "invalid age" и завершите программу через return.
// 	if false {
// 		fmt.Println("invalid age")
// 		return
// 	}

// 	// TODO: Проверьте корректность флага документа по условию задачи.
// 	// TODO: Если флаг некорректный — выведите "invalid id flag" и завершите программу через return.
// 	if false {
// 		fmt.Println("invalid id flag")
// 		return
// 	}

// 	// TODO: Реализуйте логику отказа во входе после успешной валидации.
// 	// TODO: Если нужно отказать — выведите "denied" и завершите программу через return.
// 	if false {
// 		fmt.Println("denied")
// 		return
// 	}

// 	fmt.Println("allowed")
// }


// #_____________________________
package main

import "fmt"

func main() {
	var age, hasID int
	fmt.Scan(&age, &hasID)

	// Guard clause: сначала отсекаем "сломанные" данные.
	if age < 0 || age > 130 {
		fmt.Println("invalid age")
		return
	}

	// Guard clause: флаг документа должен быть строго 0 или 1.
	if hasID != 0 && hasID != 1 {
		fmt.Println("invalid id flag")
		return
	}

	// Плоская логика: отказ — отдельной ранней веткой.
	if age < 18 || hasID == 0 {
		fmt.Println("denied")
		return
	}

	// Успешная ветка в самом конце, без глубокой вложенности.
	fmt.Println("allowed")
}
