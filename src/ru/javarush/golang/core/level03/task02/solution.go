// package main

// import "fmt"

// func main() {
// 	var userRole string
// 	fmt.Scan(&userRole)

// 	// Флажки разрешений: только сравнение строк через == и != (без if/else).
// 	var isAdmin bool
// 	var isGuest bool
// 	var isNotUser bool

// 	// TODO: Вычислите значения isAdmin, isGuest, isNotUser через сравнение userRole со строками из условия (используйте только == и !=, без if/else).

// 	// Ровно три bool через пробел, без лишнего текста.
// 	fmt.Printf("%t %t %t", isAdmin, isGuest, isNotUser)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var userRole string
	fmt.Scan(&userRole)

	// Флажки разрешений: только сравнение строк через == и != (без if/else).
	isAdmin := userRole == "admin"
	isGuest := userRole == "guest"
	isNotUser := userRole != "user"

	// Ровно три bool через пробел, без лишнего текста.
	fmt.Printf("%t %t %t", isAdmin, isGuest, isNotUser)
}
