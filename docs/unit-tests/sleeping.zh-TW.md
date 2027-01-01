# 睡覺（`core/sleeping`）

## SleepRulesTest

按一下床會怎樣，以及怎麼回報。

| 測試 | 檢查什麼 |
|---|---|
| `tellsThatThePlayerHasSleptAndWhatTheBedIsNow` | 過了夜晚，床成為重生點；乾草床不會，而且會壞掉 |
| `byDayItOnlySetsTheSpawn` | 白天會說沒有睡，但重生點設好了 |
| `byDayABedThatSetsNoSpawnIsOfNoUse` | 白天的乾草床會拒絕，提示會說什麼時候再睡 |
| `wakingUpAtNightIsNoSleep` | 早上之前就醒來是錯誤，也會說床現在怎樣 |
| `whatEndsItSaysWhatTheBedIsNow` | 躺下之後被攻擊之類的事中斷時，也會說床現在怎樣；剛按下去就中斷時，只說可能怎樣 |
| `saysThatOthersKeepTheNight` | 夜晚過不去時的原因；伺服器說過時，也寫出睡了幾個人、要幾個人 |
| `saysThatTheNightNeverPassesInThisWorld` | 世界不能靠睡覺度過夜晚時的原因 |
| `wakingUpAtTheSameTimeMeansThatTheNightNeverPasses` | 醒來時時間完全沒有前進，原因也是這個 |
| `namesTheMonsters` | 列出附近的怪物，並說重生點設好了 |
| `monstersThatAreGoneAreNoReasonAnyMore` | 怪物已經不在時，提示會說再睡一次 |
| `namesWhatIsAboveTheBed` | 擋住床上方的方塊還在時，會寫出是哪一個 |
| `aBedForSomebodyElseIsRefused` | 有人在睡的床會拒絕，提示會寫出最近的空床 |
| `saysWhenNoOtherBedIsFree` | 附近沒有空床時的原因，以及接下來怎麼辦的提示 |
| `aBedTooFarAwayIsRefused` | 太遠而不能躺下的床會拒絕 |
| `thePlayerLiesDownWithinThreeBlocksToASideAndTwoUpOrDown` | 每個方向離床多遠躺得下、多遠躺不下 |
| `aBedThatExplodesIsRefused` | 床會爆炸的地方會拒絕 |
| `aStrawBedBreaksWhereOthersExplode` | 在那裡也不能用乾草床，原因是它會壞掉 |
| `whereNobodyKnowsWhatABedDoesItIsRefusedAsWell` | 在其他模組的維度，原因只說可能會爆炸或壞掉 |

## SleepProgressTest

從按一下床到玩家醒來，每個 tick 該做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `thePlayerClicksOnTheBedAndSleepsUntilTheyAreAwake` | 按一下、等伺服器、躺著等，玩家醒來就結束 |
| `theReplyWaitsUntilTheNewTimeOfDayIsKnown` | 玩家醒來後再等一個 tick，事件才會說已經早上 |
| `remembersThatThePlayerHasLainInBed` | 玩家躺過床這件事會記住，起床之後也一樣 |
| `aRefusalEndsIt` | 伺服器不讓玩家睡時結束 |
| `aNightThatDoesNotPassEndsIt` | 躺了 10 秒就結束，但伺服器說睡的人不夠時不算 |
| `whereTheNightAlwaysStaysThePlayerGetsUpAsSoonAsTheyLie` | 伺服器說夜晚過不去時，玩家一躺下就結束 |
| `aPlayerWhoCannotClickEndsIt` | 太久沒辦法按時結束 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應時結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |
| `waitsForOthersUntilTheCallIsNearlyOver` | 睡的人不夠時躺著等，到還來得及回傳的時候才起床 |
| `onceEnoughLieInBedTheNightHasItsTimeToPass` | 睡的人夠了之後，不管之前等了多久，都再等 10 秒讓夜晚過去 |
