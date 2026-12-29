# 丟東西（`core/dropping`）

## DropRulesTest

丟哪幾堆，往哪個方向丟。

| 測試 | 檢查什麼 |
|---|---|
| `withoutANumberAllOfItGoes` | 沒寫數量時，這種物品全部丟掉，其他的不動 |
| `smallStacksGoFirst` | 先丟最少的那堆，不夠的才從下一堆拿 |
| `theLastStackIsLeftAloneWhenTheOthersAreEnough` | 用不到的那堆不會動 |
| `anEnchantedToolStaysAsLongAsPossible` | 沒附魔的比附魔的先丟，即使附魔的更舊 |
| `ofToolsTheMostWornOneGoesFirst` | 都沒附魔時，先丟剩餘次數最少的 |
| `ofEqualStacksTheFirstOneGoes` | 條件都一樣時，先丟物品欄裡排在前面的那堆 |
| `whatIsNotCarriedCannotBeDropped` | 沒帶著時拒絕 |
| `exactlyAsManyAsAreCarriedCanGo` | 要丟的數量剛好等於帶著的數量時，全部丟掉 |
| `whenThereAreTooFewNoneGoes` | 帶的比要丟的少時拒絕，原因寫出有幾個 |
| `itIsThrownAsFarAwayAsPossible` | 沒有目標時，選最後離玩家最遠的方向 |
| `itIsThrownAsCloseToTheTargetAsPossible` | 有目標時，選最後離目標最近的方向 |
| `aWayOnWhichItComesBackIsNotTaken` | 會被撿回來的方向不選，即使落點比較遠 |
| `whereItAlwaysComesBackNothingIsThrown` | 每個方向都會被撿回來時拒絕，原因寫出會落在哪裡 |
| `nothingIsThrownTowardATargetTooClose` | 有目標時也一樣，原因會寫出目標 |
