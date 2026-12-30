// package main

// import "fmt"

// func main() {
// 	// Базовый каркас Go-программы: package main + func main() + fmt

// 	var playerScore int = 10

// 	// TODO: Увеличьте playerScore первой сокращённой операцией присваивания из условия.
// 	playerScore += 0
// 	fmt.Printf("score=%d\n", playerScore)

// 	// TODO: Измените playerScore второй сокращённой операцией присваивания из условия.
// 	playerScore -= 0
// 	fmt.Printf("score=%d\n", playerScore)

// 	// TODO: Измените playerScore третьей сокращённой операцией присваивания из условия.
// 	playerScore *= 1
// 	fmt.Printf("score=%d\n", playerScore)

// 	// TODO: Измените playerScore четвёртой сокращённой операцией присваивания из условия.
// 	playerScore /= 1
// 	fmt.Printf("score=%d\n", playerScore)
// }


// #_____________________________
package main

import "fmt"

func main() {
	// Базовый каркас Go-программы: package main + func main() + fmt 

	var playerScore int = 10

	// Меняем счёт строго сокращёнными операторами и печатаем после каждого шага.
	playerScore += 7
	fmt.Printf("score=%d\n", playerScore)

	playerScore -= 3
	fmt.Printf("score=%d\n", playerScore)

	playerScore *= 2
	fmt.Printf("score=%d\n", playerScore)

	playerScore /= 4
	fmt.Printf("score=%d\n", playerScore)
}
