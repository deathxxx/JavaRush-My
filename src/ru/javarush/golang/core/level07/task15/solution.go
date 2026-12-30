// package main

// import "fmt"

// func main() {
// 	var incomingValue int64
// 	fmt.Scan(&incomingValue)

// 	// TODO: Реализуйте явную проверку, помещается ли incomingValue в диапазон int8.
// 	// TODO: Используйте if/else: в ветке успеха — безопасно преобразуйте к int8 и выведите число,
// 	// TODO: иначе — выведите строку OVERFLOW.
// 	fitsInt8 := false

// 	if fitsInt8 {
// 		// TODO: Выполните преобразование к int8 только после успешной проверки диапазона.
// 		fmt.Println(0)
// 	} else {
// 		fmt.Println("OVERFLOW")
// 	}
// }


// #_____________________________
package main

import "fmt"

func main() {
	var incomingValue int64
	fmt.Scan(&incomingValue)

	// Диапазон int8: -128..127, проверяем до преобразования 
	if incomingValue >= -128 && incomingValue <= 127 {
		// В эту ветку попадаем только если значение точно влезает в int8
		v := int8(incomingValue)
		fmt.Println(v)
	} else {
		fmt.Println("OVERFLOW")
	}
}
