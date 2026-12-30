// package main

// import "fmt"

// // Смысловые типы, чтобы не мешать разные значения в одном int.
// type TaskID int
// type Status int
// type Days int

// const (
// 	StatusNew  Status = 0
// 	StatusDone Status = 1
// )

// func main() {
// 	var rawID, rawStatus, rawDays int
// 	fmt.Scan(&rawID, &rawStatus, &rawDays)

// 	// Явные конверсии из "сырого" int в доменные типы.
// 	id := TaskID(rawID)
// 	status := Status(rawStatus)
// 	days := Days(rawDays)


// 	// Временный вывод-заглушка (не соответствует требованиям задачи).
// 	fmt.Printf("task #%d: status not implemented\n", id)
// }


// #_____________________________
package main

import "fmt"

// Смысловые типы, чтобы не мешать разные значения в одном int.
type TaskID int
type Status int
type Days int

const (
	StatusNew  Status = 0
	StatusDone Status = 1
)

func main() {
	var rawID, rawStatus, rawDays int
	fmt.Scan(&rawID, &rawStatus, &rawDays)

	// Явные конверсии из "сырого" int в доменные типы.
	id := TaskID(rawID)
	status := Status(rawStatus)
	days := Days(rawDays)

	if status == StatusDone {
		// days используем как Days, без обратной конверсии в int.
		fmt.Printf("task #%d: done in %d days\n", id, days)
	} else if status == StatusNew {
		fmt.Printf("task #%d: new\n", id)
	} else {
		// Для неизвестного статуса выводим именно сырой код rawStatus.
		fmt.Printf("task #%d: invalid status (%d)\n", id, rawStatus)
	}
}
