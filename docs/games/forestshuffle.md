# Forest Shuffle (Forêt mixte)

- **Players**: 2–5 (equipment: board box). `gameType = "forest_shuffle"`.
- One-shot tally per player at the end of the game, saved with the **Finish game** button.
  Same layout as `HarmoniesGameActivity`.
- Base game only. The sheet is long: it keeps its scroll position when rebuilt.
- Tree species are written out (label column of 76 dp): emoji cannot tell them apart.

## Trees (quantity entered, points computed)

| Species | Points |
|---|---|
| Linden | 1 each, 3 each with the most (ties included) |
| Oak | 10 each with the 8 species |
| Silver Fir | 2 per card attached to the firs (entered after the quantity) |
| Birch | 1 each |
| Beech | 5 each with at least 4 |
| Sycamore | each scores 1 per tree, saplings included |
| Douglas Fir | 5 each |
| Horse Chestnut | 1, 4, 9, 16, 25, 36, 49 (7 or more) |

Saplings are a separate row: trees, but not a species.

## Species scored by the app (quantity picked, points computed)

| Species | Position | Points |
|---|---|---|
| Fireflies | below | 0, 10, 15, 20 (4 or more) |
| Fire Salamander | below | 5, 15, 25 (3 or more) |
| Common Toad | below | 5 per toad sharing a spot |
| Digitalis | below | 1, 3, 6, 10, 15 by different plants, per Digitalis |
| Hare | left / right | number of hares squared |
| Bats | left / right | 5 each with at least 3 different species |
| Butterflies | above | per collection: 0, 3, 6, 12, 20, 35, 55, 80 ("+" adds a collection) |

## Other cards (free points, "+" adds a line)

- Above: birds
- Below: mushrooms, insects, plants, other animals
- Left / right: birds, insects, other animals
- Cave: number of cards, 1 pt each

Violet Carpenter Bees are not handled.

## Cell display

Score in the middle, quantities bottom-right (`6 (2)` when there are two). Subtotal rows show
the subtotal in the middle and "+" on the right, with best / worst colors; entries stay neutral.

An "=" row closes the trees, above, below and left / right sections. Counted species rows are
labelled by emoji: 🐝 fireflies, 🦎 salamanders, 🐸 toads, 🌺 digitalis, 🐇 hares, 🦇 bats; 🦊 is
"other animals". The butterfly "+" is needed: duplicated species make further collections.
