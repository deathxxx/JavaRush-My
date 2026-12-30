// package main

// import (
// 	"errors"
// 	"fmt"
// 	"strconv"
// )

// func parseIntStrict(s string) (int, error) {
// 	// TODO: Реализуйте строгий парсинг строки в int через strconv.
// 	// TODO: При любой ошибке парсинга возвращайте (0, non-nil error) с текстом ошибки из условия.

// 	v, err := strconv.Atoi(s)
// 	if err != nil {
// 		// В шаблоне намеренно используется не тот текст ошибки, что в условии.
// 		return 0, errors.New("invalid integer: " + s)
// 	}

// 	// В шаблоне намеренно добавлено лишнее ограничение (запрет отрицательных),
// 	// хотя по условию отрицательные числа — корректный ввод.
// 	if v < 0 {
// 		return 0, errors.New("invalid integer: negative values are not supported")
// 	}

// 	return v, nil
// }

// func safeDivInt(a, b int) (int, error) {
// 	// TODO: Реализуйте безопасное целочисленное деление a/b.
// 	// TODO: При b == 0 возвращайте (0, errors.New(...)) с текстом ошибки из условия.

// 	if b == 0 {
// 		// В шаблоне намеренно используется не тот текст ошибки, что в условии.
// 		return 0, errors.New("divide by zero")
// 	}

// 	return a / b, nil
// }

// func calcOneOp(a int, op string, b int) (int, error) {
// 	// TODO: Реализуйте вычисление одной операции по оператору op.
// 	// TODO: Поддержите +, -, *, /.
// 	// TODO: Для деления используйте safeDivInt (не делите напрямую).
// 	// TODO: Для неизвестного оператора возвращайте (0, non-nil error) с текстом ошибки из условия.

// 	switch op {
// 	case "+":
// 		return a + b, nil
// 	case "-":
// 		return a - b, nil
// 	default:
// 		// В шаблоне умышленно не реализованы * и /.
// 		return 0, errors.New("unknown operator")
// 	}
// }

// func main() {
// 	var aStr, op, bStr string
// 	fmt.Scan(&aStr, &op, &bStr)

// 	a, err := parseIntStrict(aStr)
// 	if err != nil {
// 		fmt.Printf("error: %s\n", err)
// 		return
// 	}

// 	b, err := parseIntStrict(bStr)
// 	if err != nil {
// 		fmt.Printf("error: %s\n", err)
// 		return
// 	}

// 	res, err := calcOneOp(a, op, b)
// 	if err != nil {
// 		fmt.Printf("error: %s\n", err)
// 		return
// 	}

// 	fmt.Printf("result = %d\n", res)
// }


// #_____________________________
package main

import (
	"errors"
	"fmt"
	"strconv"
)

func parseIntStrict(s string) (int, error) {
	// Строгий парсинг: либо int, либо ошибка (без "спец-значений").
	v, err := strconv.Atoi(s)
	if err != nil {
		return 0, errors.New("invalid integer")
	}
	return v, nil
}

func safeDivInt(a, b int) (int, error) {
	// По требованиям ошибка должна быть ровно с таким текстом.
	if b == 0 {
		return 0, errors.New("division by zero")
	}
	return a / b, nil
}

func calcOneOp(a int, op string, b int) (int, error) {
	switch op {
	case "+":
		return a + b, nil
	case "-":
		return a - b, nil
	case "*":
		return a * b, nil
	case "/":
		return safeDivInt(a, b)
	default:
		return 0, errors.New("unknown operator")
	}
}

func main() {
	var aStr, op, bStr string
	fmt.Scan(&aStr, &op, &bStr)

	a, err := parseIntStrict(aStr)
	if err != nil {
		fmt.Printf("error: %s\n", err)
		return
	}

	b, err := parseIntStrict(bStr)
	if err != nil {
		fmt.Printf("error: %s\n", err)
		return
	}

	res, err := calcOneOp(a, op, b)
	if err != nil {
		fmt.Printf("error: %s\n", err)
		return
	}

	fmt.Printf("result = %d\n", res)
}
