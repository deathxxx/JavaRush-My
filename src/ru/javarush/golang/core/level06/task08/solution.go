// package main

// import "fmt"

// func main() {
// 	var title string
// 	var planned int
// 	var spent float64
// 	var done bool

// 	// Ввод строго в указанном порядке, title читаем до пробела.
// 	fmt.Scan(&title, &planned, &spent, &done)

// 	// TODO: Вычислите isBig по условию задачи на основе planned (сравнение int).
// 	isBig := false

// 	// TODO: Вычислите isLong по условию задачи на основе spent (сравнение float64).
// 	// Важно: используйте isLong только при расчёте needsAttention.
// 	isLong := false

// 	// TODO: Вычислите needsAttention по условию задачи, используя !, &&, || и скобки.
// 	// Подсказка по форме: needsAttention должен зависеть от done, isBig и isLong.
// 	needsAttention := false

// 	// TODO: Сформируйте строку статуса через конкатенацию (+) в нужном формате
// 	// и в зависимости от done.
// 	status := title + ": IN PROGRESS"
// 	if done {
// 		// TODO: Исправьте статус для случая done == true.
// 		status = title + ": IN PROGRESS"
// 	}

// 	// Ровно три строки и в точном порядке.
// 	fmt.Println(status)
// 	fmt.Println("isBig=" + fmt.Sprint(isBig))
// 	fmt.Println("needsAttention=" + fmt.Sprint(needsAttention))
// }


// #_____________________________
package main

import "fmt"

func main() {
	var title string
	var planned int
	var spent float64
	var done bool

	// Ввод строго в указанном порядке, title читаем до пробела.
	fmt.Scan(&title, &planned, &spent, &done)

	// planned >= 5
	isBig := planned >= 5

	// spent >= 3.0 (используем только для needsAttention)
	isLong := spent >= 3.0

	// (!done) && (isBig || isLong) — важно сохранить скобки.
	needsAttention := (!done) && (isBig || isLong)

	// Формируем статус через конкатенацию.
	status := title + ": IN PROGRESS"
	if done {
		status = title + ": DONE"
	}

	// Ровно три строки и в точном порядке.
	fmt.Println(status)
	fmt.Println("isBig=" + fmt.Sprint(isBig))
	fmt.Println("needsAttention=" + fmt.Sprint(needsAttention))
}
