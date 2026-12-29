# 切石頭（`core/cutting`）

## CutRulesTest

切石機能用一種方塊做什麼、什麼時候不切，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatAStonecutterDoesNotCutIsRefused` | 泥土會拒絕，有寫和沒寫要做成什麼都一樣 |
| `whatItDoesNotMakeOfTheBlockIsRefused` | 用石頭做橡木半磚會拒絕；石半磚和只看清單不會 |
| `theListIsInOrderAndTellsHowManyComeOutOfOne` | 可以做的東西照 id 排列，並寫出一個方塊能做幾個 |
| `fewerBlocksThanOrderedAreRefused` | 原因會說有幾個；剛好夠就沒問題 |
| `everythingThatComesOutNeedsRoom` | 原因會說放得下幾個；剛好放得下就沒問題 |
| `theReplyTellsWhatWasMadeAndWhatIsLeft` | 用五個石頭做出十個半磚後的回傳內容 |
| `whatTheServerHasNotCutIsTold` | 一個也沒切，和只切了一部分時的原因 |
| `whatFellOnTheGroundIsTold` | 算出做出來的東西玩家少拿到幾個，拿到一樣多或更多時是零個；原因會說掉了幾個 |
| `anErrorAfterTakingItSaysWhatIsKnown` | 原因會說可能已經做了、怎麼看出沒有做；確認之後則說切了什麼、有幾個掉在地上 |
