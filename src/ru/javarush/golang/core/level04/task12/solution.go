// package main

// import "fmt"

// func main() {
// 	var levelRow string
// 	fmt.Scan(&levelRow)

// 	var fixedRow string
// 	var replacedCount int

// 	for _, v := range levelRow {
// 		_ = v
// 		// TODO: Реализуйте обработку каждого символа строки через range.
// 		// TODO: Если текущий символ равен '#', добавьте в fixedRow "*" и увеличьте replacedCount.
// 		// TODO: Иначе добавьте в fixedRow текущий символ без изменений (как строку).
// 	}

// 	fmt.Println(fixedRow)
// 	fmt.Println(replacedCount)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var levelRow string
	fmt.Scan(&levelRow)

	var fixedRow string
	var replacedCount int

	for _, v := range levelRow {
		// Важно: обходим строку через range, v — это rune.
		if v == '#' {
			fixedRow += "*"
			replacedCount++
		} else {
			fixedRow += string(v)
		}
	}

	fmt.Println(fixedRow)
	fmt.Println(replacedCount)
}
