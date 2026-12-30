// package main

// import "fmt"

// func main() {
// 	var login string
// 	var code int

// 	fmt.Scan(&login, &code)

// 	var isAdmin bool = false
// 	// TODO: Сравните login с "admin" и запишите результат в isAdmin (только через ==).

// 	var isCodeOK bool = false
// 	// TODO: Сравните code с 4321 и запишите результат в isCodeOK (только через ==).

// 	var canEnter bool = false
// 	// TODO: Вычислите canEnter как isAdmin && isCodeOK (только через &&).

// 	fmt.Printf("canEnter=%v\n", canEnter)

// 	if canEnter {
// 		fmt.Println("ACCESS GRANTED")
// 	} else {
// 		fmt.Println("ACCESS DENIED")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var login string
	var code int

	fmt.Scan(&login, &code)

	// Админ — только если логин ровно "admin"
	var isAdmin bool = login == "admin"
	// Код верный — только 4321
	var isCodeOK bool = code == 4321

	// Можно войти только при выполнении обоих условий
	var canEnter bool = isAdmin && isCodeOK

	fmt.Printf("canEnter=%v\n", canEnter)

	if canEnter {
		fmt.Println("ACCESS GRANTED")
	} else {
		fmt.Println("ACCESS DENIED")
	}
}
