# 選擇哪一疊、東西到了哪裡（`core/items`）

## StackTest

同一種物品有好幾疊時從哪一疊拿，`drop` 等工具會用到。

| 測試 | 檢查什麼 |
|---|---|
| `onlyTheItemItselfIsCounted` | 這種物品的每一疊都算進去，其他的不算 |
| `smallStacksGoFirstEitherWay` | 先拿最少的那疊，不夠的才從下一疊拿；送出去和拿進來都一樣 |
| `thePlainestAndMostWornIsMissedLeast` | 要送出去時：附魔最少的優先，再來是剩餘次數最少的，再來是排在前面的 |
| `theBestHasTheMostEnchantmentsAndThenTheMostUses` | 要拿進來時：附魔最多的優先，再來是剩餘次數最多的，再來是排在前面的 |
| `whatDoesNotWearOutLastsLongest` | 不會磨損的，當作剩餘次數最多 |
| `withTooFewAllOfThemGo` | 比要的少時，全部拿走 |

## EnchantmentWishTest

物品有沒有 AI 要的附魔，`break_block`、`mine` 和 `anvil` 會用到。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAWishEveryItemFits` | 沒有指定時，什麼物品都符合 |
| `anEnchantmentFitsWithAndWithoutItsLevel` | 有幸運 III 的物品，符合 `fortune` 和 `fortune:3`，前面有 `minecraft:` 也可以，但不符合 `fortune:2` |
| `whatTheItemLacksDoesNotFit` | 別的附魔、只寫一部分的名稱或空的文字，都不符合 |
| `ofSeveralItHasToHaveAll` | 用逗號隔開好幾種時，物品每一種都要有 |

## ArrivalProgressTest

飛向玩家的東西（例如 `fish` 釣到的）要追蹤多久。

| 測試 | 檢查什麼 |
|---|---|
| `aCatchIsFollowedUntilThePlayerHasIt` | 東西一進到物品欄就結束 |
| `aLineWithoutACatchIsOverSoon` | 什麼都沒有時，半秒後結束 |
| `aCatchCanBeInTheInventoryBeforeItIsSeen` | 這段時間裡出現在物品欄的也算，就算沒有看到它飛過來 |
| `aCatchThatFloatsIsNotFollowedForever` | 一直在動的東西追蹤 3 秒 |
| `oneThatLiesOnTheGroundIsWatchedALittleLonger` | 躺著不動的再看 5 刻 |
| `oneThatBouncesIsNotFollowedForever` | 時而躺著、時而移動的，不會重新計算 |
| `theInventoryCanTakeSomeTicksToFollow` | 東西消失後，有半秒的時間可以出現在物品欄 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程，剛好在自己說的最長時間結束 |

## GainTest

物品欄多了什麼，用在客戶端沒看到東西飛過來的時候。

| 測試 | 檢查什麼 |
|---|---|
| `anItemInAnEmptySlotIsNew` | 出現在空格裡的東西 |
| `soIsMoreOfAStack` | 一疊多了一個，只說多的那一個 |
| `whatFillsUpAStackAndBeginsAnotherIsOne` | 10 個墨囊分進兩格，會說是 10 個 |
| `itIsToldAsItIsInItsSlot` | 原本就有一把弓時，新的那把會說它自己的附魔和剩餘次數 |
| `aRodThatIsCaughtIsNotTakenForTheOneInHand` | 手上的釣竿同時會損耗，但新的是另一支 |
| `whatOnlyChangesItsPlaceIsNotNew` | 玩家搬動的東西不算 |
| `norIsWhatIsUsedUp` | 變少的也不算 |
| `countsHowManyMoreThereAreOfAnItem` | 所有格子合計，某樣東西變多、變少或不變 |
