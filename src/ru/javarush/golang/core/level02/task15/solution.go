// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	var aStr, bStr string
// 	fmt.Scan(&aStr, &bStr)

// 	a, errA := 0, error(nil)
// 	b, errB := 0, error(nil)

// 	// TODO: Распарсите aStr отдельным вызовом strconv.Atoi и сохраните результат в переменные a и errA (ошибка должна быть в errA).
// 	// TODO: Распарсите bStr отдельным вызовом strconv.Atoi и сохраните результат в переменные b и errB (ошибка должна быть в errB).

// 	sum := a + b
// 	sumLine := "sum=" + strconv.Itoa(sum)

// 	errALine := "errA="
// 	errBLine := "errB="

// 	// TODO: Сформируйте errALine строго в формате `errA=<ошибка или <nil>>` (без пробелов вокруг `=`).
// 	// TODO: Сформируйте errBLine строго в формате `errB=<ошибка или <nil>>` (без пробелов вокруг `=`).
// 	// Подсказка: fmt.Sprint превращает ошибку в строку и для nil даёт <nil>.

// 	fmt.Println(sumLine)
// 	fmt.Println(errALine)
// 	fmt.Println(errBLine)
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	var aStr, bStr string
	fmt.Scan(&aStr, &bStr) // читаем ровно два строковых токена

	a, errA := strconv.Atoi(aStr) // парсим независимо и сохраняем ошибку в errA
	b, errB := strconv.Atoi(bStr) // парсим независимо и сохраняем ошибку в errB

	sum := a + b
	sumLine := "sum=" + strconv.Itoa(sum) // строка суммы строго через Itoa и конкатенацию

	fmt.Println(sumLine)
	fmt.Println("errA=" + fmt.Sprint(errA)) // fmt.Sprint(nil) даёт "<nil>", без if
	fmt.Println("errB=" + fmt.Sprint(errB))
}
