// package main

// import "fmt"

// func main() {
// 	var usedSeconds, pricePerMinuteCents, baseFeeCents int
// 	fmt.Scan(&usedSeconds, &pricePerMinuteCents, &baseFeeCents)

// 	billableMinutes := 0
// 	leftoverSeconds := 0
// 	// TODO: Посчитайте количество полных оплачиваемых минут (billableMinutes) из usedSeconds.
// 	// TODO: Посчитайте остаток секунд (leftoverSeconds), который не попал в полные минуты.

// 	variableCents := 0
// 	totalCents := 0
// 	// TODO: Посчитайте переменную часть стоимости (variableCents) в центах.
// 	// TODO: Посчитайте итоговую стоимость (totalCents) в центах с учётом базовой платы.

// 	euros := 0
// 	cents := 0
// 	// TODO: Разбейте totalCents на евро (euros) и центы (cents) с помощью целочисленной арифметики.

// 	fmt.Printf("%d %02d %d", euros, cents, leftoverSeconds)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var usedSeconds, pricePerMinuteCents, baseFeeCents int
	fmt.Scan(&usedSeconds, &pricePerMinuteCents, &baseFeeCents)

	// Оплачиваем только полные минуты, остаток секунд считаем отдельно.
	billableMinutes := usedSeconds / 60
	leftoverSeconds := usedSeconds % 60

	variableCents := billableMinutes * pricePerMinuteCents
	totalCents := baseFeeCents + variableCents

	euros := totalCents / 100
	cents := totalCents % 100

	fmt.Printf("%d %02d %d", euros, cents, leftoverSeconds)
}
