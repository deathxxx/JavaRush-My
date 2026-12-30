// package main

// import "fmt"

// func main() {
// 	// read
// 	var pagesFirstBook int
// 	var pagesSecondBook int
// 	fmt.Scan(&pagesFirstBook, &pagesSecondBook)

// 	// parse
// 	// (ввод уже int, преобразования не нужны)

// 	// compute
// 	// TODO: Вычислите сумму страниц двух книг и сохраните результат в переменную totalPages.
// 	totalPages := pagesFirstBook

// 	// print
// 	fmt.Println(totalPages)
// }


// #_____________________________
package main

import "fmt"

func main() {
	// read
	var pagesFirstBook int
	var pagesSecondBook int
	fmt.Scan(&pagesFirstBook, &pagesSecondBook)

	// parse
	// (ввод уже int, преобразования не нужны)

	// compute
	totalPages := pagesFirstBook + pagesSecondBook

	// print
	fmt.Println(totalPages)
}
