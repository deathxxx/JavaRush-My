// package main

// import "fmt"

// type TrafficLight int

// // TODO: Объявите собственный тип TrafficLight на базе int (если он ещё не объявлен выше).
// // TODO: Объявите ровно один const-блок, в котором константы Red, Yellow, Green задаются через iota.
// // TODO: Не присваивайте константам Red, Yellow, Green числовые значения вручную.

// func main() {
// 	// TODO: Выведите значения Red, Yellow и Green в одной строке: три числа, разделённые одиночными пробелами.
// 	// TODO: Для вывода используйте пакет fmt.
// 	fmt.Print("")
// }


// #_____________________________
package main

import "fmt"

type TrafficLight int

const (
	Red TrafficLight = iota // iota сам проставит 0, 1, 2 по порядку
	Yellow
	Green
)

func main() {
	fmt.Printf("%d %d %d", Red, Yellow, Green)
}
