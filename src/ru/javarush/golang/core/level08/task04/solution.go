// package main

// import "fmt"

// func main() {
// 	var fileSize, blockSize int64
// 	fmt.Scan(&fileSize, &blockSize)

// 	// TODO: Проверьте входные данные и выведите INVALID, если fileSize < 0 или blockSize <= 0.
// 	// Сейчас проверка неполная — защищает только от деления на ноль.
// 	if blockSize == 0 {
// 		fmt.Println("INVALID")
// 		return
// 	}

// 	// TODO: Посчитайте количество блоков с округлением вверх, используя только целочисленную арифметику.
// 	// Текущая версия намеренно не учитывает "хвост" файла.
// 	blocks := fileSize / blockSize

// 	// Typed-константа (по заданию должна быть именно типизированной).
// 	const MaxBlocks uint8 = 255

// 	// TODO: Сравните blocks с MaxBlocks без ранней конвертации blocks к uint8.
// 	// Текущая версия намеренно неверная: при больших значениях произойдёт переполнение uint8.
// 	blocks8 := uint8(blocks)

// 	if blocks8 > MaxBlocks {
// 		fmt.Println("TOO MANY")
// 		return
// 	}

// 	// TODO: Делайте конвертацию к uint8 только в ветке, где blocks гарантированно не превышает MaxBlocks.
// 	fmt.Println(blocks8)
// }


// #_____________________________
package main

import "fmt"

func main() {
	var fileSize, blockSize int64
	fmt.Scan(&fileSize, &blockSize)

	// Правила безопасности: отрицательный размер файла или некорректный блок.
	if fileSize < 0 || blockSize <= 0 {
		fmt.Println("INVALID")
		return
	}

	// Округление вверх чисто целочисленной арифметикой.
	blocks := (fileSize + blockSize - 1) / blockSize

	// Typed-константа: важно для темы про typed vs untyped constants.
	const MaxBlocks uint8 = 255

	// Сравниваем с корректным согласованием типов.
	if blocks > int64(MaxBlocks) {
		fmt.Println("TOO MANY")
		return
	}

	// Конверсию делаем только в ветке, где blocks точно в диапазоне 0..255.
	fmt.Println(uint8(blocks))
}
