// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	var bonusStr string
// 	fmt.Scan(&bonusStr)

// 	if n, err := strconv.Atoi(bonusStr); err != nil {
// 		// TODO: Если строка не является целым числом, выведите ровно "не число" и завершите программу.
// 		fmt.Print("TODO")
// 		return
// 	} else {
// 		// TODO: Если преобразование успешно, выведите результат n+10 (без лишних слов).
// 		fmt.Print(n)
// 	}
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	var bonusStr string
	fmt.Scan(&bonusStr)

	// Парсим строку в int ровно через if с инициализатором, как требуется.
	if n, err := strconv.Atoi(bonusStr); err != nil {
		fmt.Print("не число")
		return
	} else {
		fmt.Print(n + 10)
	}
}
