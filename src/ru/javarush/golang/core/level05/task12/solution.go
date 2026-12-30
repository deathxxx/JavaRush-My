// package main

// import "fmt"

// func main() {
// 	var login string
// 	fmt.Scan(&login)

// 	invalid := -1

// 	for i, v := range login {
// 		if i == 0 {
// 			// TODO: Реализовать проверку первого символа логина по правилам задачи.
// 			// TODO: Если символ недопустим — установить invalid = i и завершить цикл через break.
// 			continue
// 		}

// 		_ = v
// 		// TODO: Реализовать проверку остальных символов логина по правилам задачи.
// 		// TODO: Если символ недопустим — установить invalid = i и завершить цикл через break.
// 	}

// 	if invalid == -1 {
// 		fmt.Print("OK")
// 	} else {
// 		fmt.Printf("INVALID %d", invalid)
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var login string
	fmt.Scan(&login)

	invalid := -1

	for i, v := range login {
		// Буквы разрешены везде
		isLetter := (v >= 'a' && v <= 'z') || (v >= 'A' && v <= 'Z')

		if i == 0 {
			// Первый символ: буква или подчёркивание
			if !(isLetter || v == '_') {
				invalid = i
				break
			}
			continue
		}

		// Остальные: буква, цифра или подчёркивание
		isDigit := v >= '0' && v <= '9'
		if !(isLetter || isDigit || v == '_') {
			invalid = i
			break
		}
	}

	if invalid == -1 {
		fmt.Print("OK")
	} else {
		fmt.Printf("INVALID %d", invalid)
	}
}
