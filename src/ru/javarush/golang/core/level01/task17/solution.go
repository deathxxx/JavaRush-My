// package main

// import "fmt"

// func main() {
// 	// Данные профиля (имя и город) задаются отдельными переменными.
// 	profileName := "" // TODO: задайте имя профиля (значение: Alice)
// 	profileCity := "" // TODO: задайте город профиля (значение: Berlin)

// 	// TODO: добавьте комментарий, который поясняет, где формируется вывод визитки

// 	// Печатаем визитку (сейчас формат намеренно не соответствует требованиям задачи).
// 	fmt.Println("Name:", profileName, "City:", profileCity) // TODO: выведите визитку ровно в две строки в точном формате
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Данные профиля: их легко поменять, не трогая формат вывода.
	profileName := "Alice"
	profileCity := "Berlin"

	// Формируем визитку с точным текстом в две строки.
	fmt.Println("Name:", profileName)
	fmt.Println("City:", profileCity)
}
