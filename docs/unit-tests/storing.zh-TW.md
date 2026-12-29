# 使用儲物箱（`core/storing`）

## ChestRulesTest

放進儲物箱或拿出來的是什麼、什麼時候不行，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aChestThatOpensAndThatNobodyGuardsIsNotRefused` | 上面沒有東西，也沒有豬布林時，可以打開 |
| `aLidThatCannotOpenIsRefused` | 打不開時，原因會寫出是什麼壓著 |
| `piglinsThatWouldSeeItAreNamed` | 原因會列出會被激怒的豬布林 |
| `withoutANumberAllOfEachItemGoes` | 沒寫數量時，每種物品的每一疊都移動 |
| `withANumberJustSoManyGo` | 有寫數量時就移動那麼多，剛好是全部時也一樣 |
| `theWorstIsPutInAndTheBestIsTakenOut` | 兩把弓裡，放進去的是較差的，拿出來的是較好的 |
| `whatIsNotThereIsNamed` | 玩家沒有帶著或儲物箱裡沒有的物品，原因會全部寫出來 |
| `whenThereAreTooFewNoneGoes` | 不到指定的數量時什麼都不動，原因會寫出有幾個 |
| `whatAChestDoesNotTakeIsNamed` | 原因會寫出不能放進去的物品，例如把界伏盒放進另一個界伏盒 |
| `whatFitsIsNotRefused` | 全部放得下時沒有問題 |
| `withoutRoomTheReasonSaysHowMuchThereIs` | 原因會寫出儲物箱或物品欄每種放得下幾個，放得下的不列 |
| `anErrorAfterTheMoveSaysWhatWasMoved` | 伺服器確認之前就出錯時，會寫出放進去或拿出來了什麼；什麼都沒移動時不寫 |
| `aLookListsWhatIsInIt` | 只看裡面有什麼時的回傳內容，包括大型儲物箱的另一半，以及空的儲物箱 |
| `theReplyTellsWhatWasMovedAndWhatIsCarriedNow` | 放進去和拿出來之後的回傳內容 |
| `whatIsOnlyMissingOrTooManyOnOneSideIsNotPutBack` | 一邊少了、另一邊又多了的，才算伺服器放回去的；玩家撿到的、漏斗拿走的不算 |
| `whatWasTakenBeforeThePlayerCouldIsNotTakenOut` | 玩家真正拿到幾個，就算拿出來幾個 |
| `whatAHopperTakesOutOfTheChestWasPutInAllTheSame` | 放進去之後又被漏斗拿走的，還是算放進去了 |
| `anErrorSaysWhatIsPutBackAndWhatIsNot` | 錯誤會寫出伺服器放回了什麼、留下了什麼；全部放回時就直說 |
