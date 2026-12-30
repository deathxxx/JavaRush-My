// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	var billStr, tipStr string

// 	// По условию: читаем ровно 2 значения через fmt.Scan и различаем ошибку чтения.
// 	if _, err := fmt.Scan(&billStr, &tipStr); err != nil {
// 		fmt.Println("ошибка ввода: нужно 2 значения")
// 		return
// 	}

// 	// TODO: Реализуйте парсинг billStr в int через strconv.Atoi с корректной обработкой ошибки:
// 	// TODO: при ошибке выведите "сумма должна быть целым числом" и завершите программу (return).
// 	bill, err := strconv.Atoi(billStr)
// 	if err != nil {
// 		// Временное поведение, чтобы программа продолжала работать (но не соответствовала требованиям).
// 		bill = 0
// 	}

// 	// TODO: Реализуйте парсинг tipStr в int через strconv.Atoi с корректной обработкой ошибки:
// 	// TODO: при ошибке выведите "чаевые должны быть целым числом" и завершите программу (return).
// 	tipPercent, err := strconv.Atoi(tipStr)
// 	if err != nil {
// 		// Временное поведение, чтобы программа продолжала работать (но не соответствовала требованиям).
// 		tipPercent = 0
// 	}

// 	// TODO: Добавьте логическую валидацию (отдельными if, не через err):
// 	// TODO: 1) bill не может быть отрицательной (сообщение: "сумма не может быть отрицательной")
// 	// TODO: 2) tipPercent должен быть в диапазоне 0..100 включительно (сообщение: "процент чаевых должен быть от 0 до 100")
// 	// TODO: При нарушении — печатайте сообщение и завершайте программу (return).

// 	// TODO: Посчитайте итоговую сумму только целочисленно по формуле из условия.
// 	// Временное (неверное) вычисление: сейчас считается только сумма чаевых, без суммы счёта.
// 	total := bill * tipPercent / 100

// 	fmt.Printf("итого: %d\n", total)
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	var billStr, tipStr string

	// По условию: читаем ровно 2 значения через fmt.Scan и различаем ошибку чтения.
	if _, err := fmt.Scan(&billStr, &tipStr); err != nil {
		fmt.Println("ошибка ввода: нужно 2 значения")
		return
	}

	// Парсим сумму счёта.
	bill, err := strconv.Atoi(billStr)
	if err != nil {
		fmt.Println("сумма должна быть целым числом")
		return
	}

	// Парсим процент чаевых.
	tipPercent, err := strconv.Atoi(tipStr)
	if err != nil {
		fmt.Println("чаевые должны быть целым числом")
		return
	}

	// Логическая валидация (отдельными if, не через err).
	if bill < 0 {
		fmt.Println("сумма не может быть отрицательной")
		return
	}
	if tipPercent < 0 || tipPercent > 100 {
		fmt.Println("процент чаевых должен быть от 0 до 100")
		return
	}

	// Только целочисленная арифметика.
	total := bill + bill*tipPercent/100
	fmt.Printf("итого: %d\n", total)
}
