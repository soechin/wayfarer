# Stacks, and items that come to the player (`core/items`)

## StackTest

Out of which of several stacks an item is taken, for `drop` and others.

| Test | What it checks |
|---|---|
| `onlyTheItemItselfIsCounted` | Every stack of the item counts, and nothing else |
| `smallStacksGoFirstEitherWay` | The smallest stack goes first, and only the rest comes from the next one, whether the player parts with it or gets it |
| `thePlainestAndMostWornIsMissedLeast` | To part with: fewest enchantments first, then fewest uses left, then the first |
| `theBestHasTheMostEnchantmentsAndThenTheMostUses` | To get: most enchantments first, then most uses left, then the first |
| `whatDoesNotWearOutLastsLongest` | One that does not wear out counts as having the most uses |
| `withTooFewAllOfThemGo` | When there are fewer than asked for, all are taken |

## EnchantmentWishTest

Whether an item has the enchantments that the AI asks for, for `break_block`, `mine` and `anvil`.

| Test | What it checks |
|---|---|
| `withoutAWishEveryItemFits` | When nothing is asked for, any item fits |
| `anEnchantmentFitsWithAndWithoutItsLevel` | `fortune` and `fortune:3` fit an item with Fortune III, also with `minecraft:` in front, and `fortune:2` does not |
| `whatTheItemLacksDoesNotFit` | Another enchantment, a part of a name or an empty text fits none |
| `ofSeveralItHasToHaveAll` | Of several with commas between them, the item has to have each one |

## ArrivalProgressTest

How long to follow an item that comes to the player, such as a catch of `fish`.

| Test | What it checks |
|---|---|
| `aCatchIsFollowedUntilThePlayerHasIt` | It is over as soon as the catch is in the inventory |
| `aLineWithoutACatchIsOverSoon` | When nothing comes, it is over after half a second |
| `aCatchCanBeInTheInventoryBeforeItIsSeen` | One that turns up in the inventory in that time counts, though it was never seen to fly |
| `aCatchThatFloatsIsNotFollowedForever` | A catch that keeps moving is followed for 3 seconds |
| `oneThatLiesOnTheGroundIsWatchedALittleLonger` | One that lies still is watched for 5 ticks |
| `oneThatBouncesIsNotFollowedForever` | One that lies and moves in turns does not begin the count anew |
| `theInventoryCanTakeSomeTicksToFollow` | A catch that is gone has half a second to turn up in the inventory |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## GainTest

What has come into the inventory, for an item that the client never saw.

| Test | What it checks |
|---|---|
| `anItemInAnEmptySlotIsNew` | An item in a slot that was empty |
| `soIsMoreOfAStack` | One more in a stack, and only that one is told |
| `whatFillsUpAStackAndBeginsAnotherIsOne` | 10 ink sacs that go into two slots are told as 10 |
| `itIsToldAsItIsInItsSlot` | A bow beside one that was there before is told with its own enchantments and uses |
| `aRodThatIsCaughtIsNotTakenForTheOneInHand` | The rod in hand wears out at the same time, but the other one is new |
| `whatOnlyChangesItsPlaceIsNotNew` | Items that the player moves do not count |
| `norIsWhatIsUsedUp` | Nor does a stack that gets smaller |
| `countsHowManyMoreThereAreOfAnItem` | More, fewer or as many of an item, over all slots |
