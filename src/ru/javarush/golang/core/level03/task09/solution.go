// package main

// import "fmt"

// func main() {
// 	var x, y int
// 	fmt.Scan(&x, &y)

// 	// TODO: Реализуйте проверку: точка находится строго в первом квадранте только при выполнении условий из задания.
// 	if x > 0 && y < 0 {
// 		fmt.Println("YES")
// 	} else {
// 		fmt.Println("NO")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var x, y int
	fmt.Scan(&x, &y)

	if x > 0 && y > 0 { // строго первый квадрант: обе координаты должны быть > 0
		fmt.Println("YES")
	} else {
		fmt.Println("NO")
	}
}
