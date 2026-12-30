// package main

// import "fmt"

// type OrderStatus int

// const (
// 	// TODO: Объявите константы OrderStatus через iota так, чтобы unknown соответствовал коду 0,
// 	// TODO: а "живые" статусы (created, paid, shipped) начинались с 1 (без ручной нумерации).
// 	created OrderStatus = iota
// 	paid
// 	shipped
// 	unknown
// )

// func main() {
// 	var code int
// 	fmt.Scan(&code)

// 	status := OrderStatus(code)

// 	// TODO: Выберите человекочитаемый текст через switch по status.
// 	// TODO: Нельзя сравнивать code/status с числовыми литералами 1/2/3 — используйте только enum-константы.
// 	// TODO: Для всех непонятных кодов (включая 0 и любые другие) выводите "unknown" через ветку default.
// 	switch status {
// 	default:
// 		fmt.Println("unknown")
// 	}
// }


// #_____________________________
package main

import "fmt"

type OrderStatus int

const (
	// 0 — "ничего не знаем", "живые" статусы начинаются с 1 (iota делает это сама).
	unknown OrderStatus = iota
	created
	paid
	shipped
)

func main() {
	var code int
	fmt.Scan(&code)

	status := OrderStatus(code)

	switch status {
	case created:
		fmt.Println("created")
	case paid:
		fmt.Println("paid")
	case shipped:
		fmt.Println("shipped")
	default:
		// Любой непонятный код (включая 0) — unknown.
		fmt.Println("unknown")
	}
}
