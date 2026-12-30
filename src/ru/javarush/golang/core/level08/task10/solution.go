// package main

// import "fmt"

// type Command int
// type Priority int

// const (
// 	// TODO: Описать перечисление команд через iota в отдельном const-блоке:
// 	// TODO: CmdStart=0, CmdStop=1, CmdRestart=2 (тип Command).
// 	CmdStart   Command = 0
// 	CmdStop    Command = 0
// 	CmdRestart Command = 0
// )

// const (
// 	// TODO: Описать перечисление приоритетов через iota во втором (независимом) const-блоке:
// 	// TODO: PrLow=0, PrHigh=1 (тип Priority).
// 	PrLow  Priority = 0
// 	PrHigh Priority = 0
// )

// func main() {
// 	fmt.Println(CmdStart, CmdStop, CmdRestart)
// 	fmt.Println(PrLow, PrHigh)
// }


// #_____________________________
package main

import "fmt"

type Command int
type Priority int

const (
	// iota в новом const-блоке снова начинается с 0
	CmdStart Command = iota
	CmdStop
	CmdRestart
)

const (
	// независимый iota: этот блок тоже стартует с 0
	PrLow Priority = iota
	PrHigh
)

func main() {
	fmt.Println(CmdStart, CmdStop, CmdRestart)
	fmt.Println(PrLow, PrHigh)
}
