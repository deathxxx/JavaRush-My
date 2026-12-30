// package main

// import (
// 	"fmt"
// 	"strconv"
// )

// func main() {
// 	// read
// 	var totalStr string
// 	var boxSizeStr string
// 	fmt.Scan(&totalStr, &boxSizeStr)

// 	// parse
// 	total := 0
// 	boxSize := 0
// 	// TODO: Распарсите totalStr и boxSizeStr в int через strconv.Atoi (каждое значение отдельно) и запишите результат в total и boxSize.

// 	// compute
// 	fullBoxes := 0
// 	restItems := 0
// 	// TODO: Вычислите количество полных коробок и остаток, используя целочисленные операции / и % (получите значения для fullBoxes и restItems).

// 	// print
// 	out := "boxes=" + strconv.Itoa(fullBoxes) + ";rest=" + strconv.Itoa(restItems)
// 	// TODO: Сформируйте итоговую строку строго в формате boxes=<число>;rest=<число> через конкатенацию и strconv.Itoa, затем выведите ровно одну строку без пробелов.
// 	fmt.Print(out)
// }


// #_____________________________
package main

import (
	"fmt"
	"strconv"
)

func main() {
	// read
	var totalStr string
	var boxSizeStr string
	fmt.Scan(&totalStr, &boxSizeStr)

	// parse
	total, _ := strconv.Atoi(totalStr)
	boxSize, _ := strconv.Atoi(boxSizeStr)

	// compute
	fullBoxes := total / boxSize
	restItems := total % boxSize

	// print
	out := "boxes=" + strconv.Itoa(fullBoxes) + ";rest=" + strconv.Itoa(restItems)
	fmt.Print(out)
}
