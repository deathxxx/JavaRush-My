// package main

// import "fmt"

// func main() {
// 	// По условию: строго var с явным типом int
// 	var reportBase int = 1

// 	// TODO: Вычислите reportDouble через короткое объявление (:=) по формуле из условия задачи.
// 	reportDouble := 0

// 	// TODO: Вычислите reportResult через короткое объявление (:=) ровно по выражению из условия задачи (без перестановок).
// 	reportResult := 0

// 	fmt.Printf("x=%d y=%d z=%d\n", reportBase, reportDouble, reportResult)
// }


// #_____________________________
package main

import "fmt"

func main() {
	// По условию: строго var с явным типом int
	var reportBase int = 1

	// По условию: короткие объявления через :=
	reportDouble := reportBase * 2
	reportResult := 5*reportDouble*reportDouble + 2*reportDouble + 3

	fmt.Printf("x=%d y=%d z=%d\n", reportBase, reportDouble, reportResult)
}
