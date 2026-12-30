// package main

// import "fmt"

// func main() {
// 	// Две формы объявления переменных: var с явным типом и короткое :=
// 	var travelerName string
// 	travelerAge := 0
// 	var travelerCity string

// }


// #_____________________________
package main

import "fmt"

func main() {
	// Две формы объявления переменных: var с типом и короткое :=
	var travelerName string = "Amigo"
	travelerAge := 21
	var travelerCity string = "Goa"

	fmt.Printf("name=%s age=%d city=%s\n", travelerName, travelerAge, travelerCity)
}
