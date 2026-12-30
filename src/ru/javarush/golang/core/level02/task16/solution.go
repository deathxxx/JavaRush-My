// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	var baseStr, bonusStr, taxRateStr string

// 	// По условию читаем ровно 3 строки
// 	fmt.Scan(&baseStr, &bonusStr, &taxRateStr)

// 	// TODO: Распарсите baseStr в base через strconv.Atoi и сохраните ошибку в errBase (отдельный вызов Atoi).
// 	base := 0
// 	var errBase error

// 	// TODO: Распарсите bonusStr в bonus через strconv.Atoi и сохраните ошибку в errBonus (отдельный вызов Atoi).
// 	bonus := 0
// 	var errBonus error

// 	// TODO: Распарсите taxRateStr в rate через strconv.Atoi и сохраните ошибку в errRate (отдельный вызов Atoi).
// 	rate := 0
// 	var errRate error

// 	// TODO: Вычислите income, tax и net только целочисленной арифметикой (без float).
// 	income := 0
// 	tax := 0
// 	net := 0

// 	// TODO: Сформируйте строки для income, tax и net через strconv.Itoa и конкатенацию без пробелов вокруг '='.
// 	fmt.Println("income=" + strconv.Itoa(income))
// 	fmt.Println("tax=" + strconv.Itoa(tax))
// 	fmt.Println("net=" + strconv.Itoa(net))

// 	// TODO: Выведите errs в формате errs=<errBase>|<errBonus>|<errRate> в указанном порядке.
// 	fmt.Println("errs=" + fmt.Sprint(errBase) + "|" + fmt.Sprint(errBonus) + "|" + fmt.Sprint(errRate))
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	var baseStr, bonusStr, taxRateStr string

	// По условию читаем ровно 3 строки
	fmt.Scan(&baseStr, &bonusStr, &taxRateStr)

	// По условию: три отдельных Atoi и три отдельных error
	base, errBase := strconv.Atoi(baseStr)
	bonus, errBonus := strconv.Atoi(bonusStr)
	rate, errRate := strconv.Atoi(taxRateStr)

	// Только int-арифметика (деление — целочисленное)
	income := base + bonus
	tax := income * rate / 100
	net := income - tax

	// Числа в строках формируем через Itoa и конкатенацию
	fmt.Println("income=" + strconv.Itoa(income))
	fmt.Println("tax=" + strconv.Itoa(tax))
	fmt.Println("net=" + strconv.Itoa(net))

	// Ошибки печатаем как есть: nil станет "<nil>"
	fmt.Println("errs=" + fmt.Sprint(errBase) + "|" + fmt.Sprint(errBonus) + "|" + fmt.Sprint(errRate))
}
