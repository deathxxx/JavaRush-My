// package main

// import (
// 	"bufio"
// 	"fmt"
// 	"os"
// 	"strconv"
// )

// func main() {
// 	// read
// 	scanner := bufio.NewScanner(os.Stdin)
// 	scanner.Scan()
// 	priceStr := scanner.Text()
// 	scanner.Scan()
// 	paidStr := scanner.Text()

// 	// parse
// 	priceCents, _ := strconv.Atoi(priceStr)
// 	paidCents, _ := strconv.Atoi(paidStr)

// 	// compute
// 	changeCents := 0
// 	changeDollars := 0
// 	changeRestCents := 0
// 	// TODO: вычислите сдачу в центах (changeCents) и разложите её на доллары (changeDollars) и оставшиеся центы (changeRestCents)

// 	// print
// 	fmt.Println(changeDollars, changeRestCents)
// }


// #_____________________________
package main

import (
	"bufio"
	"fmt"
	"os"
	"strconv"
)

func main() {
	// read
	scanner := bufio.NewScanner(os.Stdin)
	scanner.Scan()
	priceStr := scanner.Text()
	scanner.Scan()
	paidStr := scanner.Text()

	// parse
	priceCents, _ := strconv.Atoi(priceStr)
	paidCents, _ := strconv.Atoi(paidStr)

	// compute
	changeCents := paidCents - priceCents
	changeDollars := changeCents / 100
	changeRestCents := changeCents % 100

	// print
	fmt.Println(changeDollars, changeRestCents)
}
