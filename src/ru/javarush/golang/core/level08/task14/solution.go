// package main

// import "fmt"

// func main() {
// 	var flags, k uint
// 	fmt.Scan(&flags, &k)

// 	var mask uint
// 	mask = 0
// 	// TODO: Вычислите маску для бита k с помощью битового сдвига (нужен беззнаковый тип)

// 	// TODO: Определите, был ли бит k установлен ДО изменения (проверка через побитовое И),
// 	// TODO: и выведите "present" или "absent" ровно в одной строке.
// 	fmt.Println("absent")

// 	newFlags := flags
// 	// TODO: Сформируйте новое значение флагов так, чтобы бит k был включён (операция побитового ИЛИ)

// 	fmt.Printf("%d %08b\n", newFlags, newFlags)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var flags, k uint
	fmt.Scan(&flags, &k)

	var mask uint
	mask = 1 << k // маска для бита k

	if (flags & mask) != 0 { // проверяем, был ли бит установлен ДО изменения
		fmt.Println("present")
	} else {
		fmt.Println("absent")
	}

	newFlags := flags | mask // включаем бит k (после этого он точно установлен)
	fmt.Printf("%d %08b\n", newFlags, newFlags)
}
