// package main

// import "fmt"

// func main() {
// 	var budget int
// 	var purchase int
// 	var cashback int

// 	fmt.Scan(&budget, &purchase, &cashback)

// 	rest := budget

// 	// TODO: Учтите покупку: обновите rest через "=", не используйте ":=" повторно для rest
// 	// TODO: Учтите кешбэк: снова обновите rest через "=", не используйте ":=" повторно для rest

// 	fmt.Println(rest)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var budget int
	var purchase int
	var cashback int

	fmt.Scan(&budget, &purchase, &cashback)

	rest := budget
	// Важно: дальше только обновляем rest через "=", без повторного ":="
	rest = rest - purchase
	rest = rest + cashback

	fmt.Println(rest)
}
