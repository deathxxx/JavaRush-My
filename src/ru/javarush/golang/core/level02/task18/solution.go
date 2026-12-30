// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	// read
// 	var valueStr string
// 	fmt.Scan(&valueStr)

// 	// parse
// 	_ = strconv.IntSize
// 	value := 0
// 	// TODO: Преобразуйте строку valueStr в целое число через strconv.Atoi (ошибку можно игнорировать через _).

// 	// compute
// 	tripleValue := value
// 	// TODO: Вычислите утроенное значение (value * 3) и сохраните результат в переменную tripleValue.

// 	// print
// 	fmt.Println(tripleValue)
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	// read
	var valueStr string
	fmt.Scan(&valueStr)

	// parse
	value, _ := strconv.Atoi(valueStr)

	// compute
	tripleValue := value * 3

	// print
	fmt.Println(tripleValue)
}
