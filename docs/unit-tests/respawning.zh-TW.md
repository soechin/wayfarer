# 重生（`core/respawning`）

## RespawnProgressTest

從玩家死亡到可以繼續玩，每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theServerIsAskedOnceAndTheWorldLoadsBeforeThePlayerGoesOn` | 只通知伺服器一次，先等玩家復活，再等世界載入 |
| `nobodyIsAskedWhenThePlayerIsAliveAlready` | 玩家在這期間自己重生了，就馬上完成 |
| `aServerThatDoesNotAnswerEndsIt` | 5 秒沒有回應就結束 |
| `dyingAgainWhileTheWorldLoadsEndsIt` | 世界載入前又死一次，就馬上結束 |
| `aWorldThatDoesNotLoadEndsIt` | 玩家已經復活，但周圍的世界 31 秒內沒有載入就結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

## DeathCauseTest

死亡畫面那則訊息的鍵，怎麼變成告訴 AI 的詞。

| 測試 | 檢查什麼 |
|---|---|
| `theKeyOfTheMessageIsShortened` | 鍵只留下傷害的部分，例如 `lava` |
| `itIsWrittenLikeAnId` | 大寫字母改成 `_` 加小寫 |
| `itIsTheSameWhoeverWasInvolvedAndWithWhatever` | 有誰牽涉、用了有名字的物品，以及床爆炸，這些結尾都去掉 |
| `everyFallIsAFall` | 不論多高、從哪裡摔、是誰害的，都是 `fall` |
| `anotherMessageDoesNotSayWhatItWas` | 沒有鍵、鍵與死亡無關，或鍵裡有空格（回傳內容不能有空格）時，不說死因 |
| `whatThePlayerCarriedLiesWhereTheyDied` | 死後的下一步是去死亡的地方撿東西，不知道死因時也一樣 |
| `inLavaAndOutOfTheWorldItIsGone` | 死在熔岩裡或掉出世界時，說東西已經沒了 |
| `theKillerIsKept` | 兇手照給的說 |

## DeathNewsTest

`respawn` 沒有說過的死亡，什麼時候告訴 AI。

| 測試 | 檢查什麼 |
|---|---|
| `aDeathIsToldOnce` | 說一行，有死因、兇手和地點，下一次就沒有 |
| `itIsAlsoToldWithoutACause` | 不知道死因時，只說地點 |
| `onlyTheLastOfSeveralIsTold` | 死了兩次，只說第二次 |
| `nothingIsToldOnceItIsForgotten` | `respawn` 說過，或玩家離開世界之後，就不再說 |
