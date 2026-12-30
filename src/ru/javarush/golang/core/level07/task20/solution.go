// package main

// import (
// 	"fmt"
// 	"math"
// )

// func main() {
// 	var totalWeight, maxBoxWeight, boxPrice float64
// 	fmt.Scan(&totalWeight, &maxBoxWeight, &boxPrice)

// 	rawBoxes := totalWeight / maxBoxWeight

// 	// TODO: Выведите PrettyBoxes: распечатайте rawBoxes через формат "%.0f" (без math.Ceil и без перевода в целый тип)
// 	fmt.Println(rawBoxes)

// 	boxesByRule := math.Floor(rawBoxes)
// 	// TODO: Исправьте расчёт boxesByRule: по правилу нужно округлять вверх (math.Ceil), а затем печатать через "%.0f"
// 	fmt.Printf("%.0f\n", boxesByRule)

// 	total := boxesByRule * boxPrice

// 	// TODO: Выведите Total с двумя знаками после точки через формат "%.2f"
// 	fmt.Println(total)
// }


// #_____________________________
package main

import (
	"fmt"
	"math"
)

func main() {
	var totalWeight, maxBoxWeight, boxPrice float64
	fmt.Scan(&totalWeight, &maxBoxWeight, &boxPrice)

	rawBoxes := totalWeight / maxBoxWeight

	// "Красивое" округление только для вывода (без math.Ceil)
	fmt.Printf("%.0f\n", rawBoxes)

	// Правило: коробок должно хватить, поэтому округляем вверх
	boxesByRule := math.Ceil(rawBoxes)
	fmt.Printf("%.0f\n", boxesByRule)

	// Итог считаем по правилу (используем именно boxesByRule)
	total := boxesByRule * boxPrice
	fmt.Printf("%.2f\n", total)
}
