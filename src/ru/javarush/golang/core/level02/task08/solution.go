// package main

// import "fmt"

// func main() {
// 	// TODO: Задайте строковые переменные firstName, lastName, role значениями из условия задачи.
// 	firstName := "CHANGE_ME"
// 	lastName := "CHANGE_ME"
// 	role := "CHANGE_ME"

// 	// TODO: Соберите fullName конкатенацией (через +), добавив ровно один пробел между именем и фамилией.
// 	fullName := firstName + lastName

// 	// TODO: Выведите ровно 4 строки через fmt.Println в точном формате из условия (включая пробелы после двоеточия).
// 	fmt.Println("First name:", firstName)
// 	fmt.Println("Last name:", lastName)
// 	fmt.Println("Role:", role)

// 	// TODO: Используйте len(fullName) как число при выводе (не склеивайте строку и число через +).
// 	fmt.Println("Full name length:", 0)

// 	_ = fullName
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Исходные данные (по условию)
	firstName := "Ivan"
	lastName := "Petrov"
	role := "Junior Gopher"

	// Полное имя собираем конкатенацией с одним пробелом
	fullName := firstName + " " + lastName

	// Ровно 4 строки, печать через fmt.Println
	fmt.Println("First name:", firstName)
	fmt.Println("Last name:", lastName)
	fmt.Println("Role:", role)
	// Число печатаем отдельным аргументом, без склейки через +
	fmt.Println("Full name length:", len(fullName))
}
