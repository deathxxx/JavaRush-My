// package main

// import "fmt"

// func main() {
// 	var n int
// 	fmt.Scan(&n)

// 	for i := 1; i <= n; i++ {
// 		var title string
// 		// TODO: Считайте очередное название задачи в переменную title с помощью fmt.Scan(&title)

// 		// TODO: Выведите строку результата строго в формате "<номер> - <название>\n" без лишнего вывода
// 		fmt.Println(i) // временный вывод, намеренно не соответствует требованиям
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var n int
	fmt.Scan(&n)

	for i := 1; i <= n; i++ {
		var title string // по требованию: объявляем внутри цикла
		fmt.Scan(&title)

		fmt.Printf("%d - %s\n", i, title)
	}
}
