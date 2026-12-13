# Design system

Source of truth in code: `Theme.swift` / `Visuals.swift` and `Theme.kt` / `Visuals.kt`.

## Principles

1. Every element answers a question: what, how much, or when.
2. Colour means category. The accent means "act here" or "soon".
3. Buttons are as wide as their label. The add button floats within thumb reach.
4. Text must fit in Russian and German; shorten the wording before shrinking the type.

## Colour

| Token      | Light   | Dark    |
|------------|---------|---------|
| background | #F4F4F6 | #000000 |
| surface    | #FFFFFF | #1C1C1E |
| secondary  | #66666B | #9E9EA4 |
| accent     | #1F6F5C | #5CC2A5 |
| danger     | #B3261E | #FF6B61 |

Category colours are the same in both themes and always carry a white icon.

## Space and shape

4, 8, 12, 16, 24. Card radius 16; summary card 24; category tile 30 % of its size.

## Type

System fonts with Dynamic Type / font scaling; rounded on iOS. Total: large title, bold.
Screen heading: title 2, bold. Explanations and notes: footnote or subheadline, secondary colour.

## Motion

System transitions, plus a short slide between wizard steps. Nothing loops.
