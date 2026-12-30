// package main

// import "fmt"

// var appName string = "MiniApp"
// var debug bool // по умолчанию false

// func main() {
// 	var flag int
// 	fmt.Scan(&flag)

// 	var mode string

// 	// TODO: Установите глобальную переменную debug и строку mode в зависимости от значения flag (0 или 1).
// 	// TODO: Важно: не создавайте новую локальную переменную debug через ":=" — нужно обновлять глобальную через "=".

// 	fmt.Printf("%s mode=%s\n", appName, mode)
// }


// #_____________________________
package main

import "fmt"

var appName string = "MiniApp" // имя приложения задано сразу
var debug bool                 // по умолчанию false (release)

func main() {
	var flag int
	fmt.Scan(&flag)

	var mode string
	if flag == 1 {
		// Важно: обновляем глобальную debug через "=", не через ":=" (защита от shadowing)
		debug, mode = true, "debug"
	} else {
		debug, mode = false, "release"
	}

	fmt.Printf("%s mode=%s\n", appName, mode)
}
