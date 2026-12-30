# Звонок по минутам

Вы настраиваете тарификацию звонка для оператора связи. По правилам оплачиваются только полные минуты, а `“лишние”` секунды уходят в статистику как остаток. Ещё есть фиксированная базовая плата.

Программа читает `usedSeconds`, `pricePerMinuteCents` и `baseFeeCents` (все целые). Считает `billableMinutes` = `usedSeconds` `/` `60`, `leftoverSeconds` = `usedSeconds` `%` `60`, переменную часть `variableCents` = `billableMinutes` `*` `pricePerMinuteCents`, итог `totalCents` = `baseFeeCents` `+` `variableCents`. Затем выводит одной строкой: евро, центы (двумя цифрами) и остаток секунд.

## Требования

1. Программа должна прочитать три целых числа: usedSeconds, pricePerMinuteCents и baseFeeCents.
2. Программа должна вычислить billableMinutes как usedSeconds / 60 и leftoverSeconds как usedSeconds % 60, используя целочисленные операторы / и %.
3. Программа должна вычислить variableCents как billableMinutes \* pricePerMinuteCents (без деления) и totalCents как baseFeeCents + variableCents.
4. Программа должна получить euros = totalCents / 100 и cents = totalCents % 100, используя целочисленную арифметику.
