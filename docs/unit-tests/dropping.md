# Dropping items (`core/dropping`)

## DropRulesTest

Which stacks are thrown away, and which way.

| Test | What it checks |
|---|---|
| `withoutANumberAllOfItGoes` | Without a count every stack of the item goes, and nothing else |
| `smallStacksGoFirst` | The smallest stack goes first, and only the rest comes from the next one |
| `theLastStackIsLeftAloneWhenTheOthersAreEnough` | No stack is touched that is not needed |
| `anEnchantedToolStaysAsLongAsPossible` | A plain tool goes before an enchanted one, even if that is more worn |
| `ofToolsTheMostWornOneGoesFirst` | Of plain tools, the one with the fewest uses left goes first |
| `ofEqualStacksTheFirstOneGoes` | Of stacks between which nothing decides, the first one in the inventory goes |
| `whatIsNotCarriedCannotBeDropped` | It is refused when the player does not carry it |
| `exactlyAsManyAsAreCarriedCanGo` | As many as they carry go |
| `whenThereAreTooFewNoneGoes` | It is refused when they carry fewer than asked for, and the reason says how many |
| `itIsThrownAsFarAwayAsPossible` | Without a target the way that ends farthest away is taken |
| `itIsThrownAsCloseToTheTargetAsPossible` | With a target the way that ends closest to it is taken |
| `aWayOnWhichItComesBackIsNotTaken` | A way on which the player would pick it up again is not taken, even if it ends farther away |
| `whereItAlwaysComesBackNothingIsThrown` | It is refused when every way is like that, and the reason says where it would land |
| `nothingIsThrownTowardATargetTooClose` | The same with a target, which the reason names |
