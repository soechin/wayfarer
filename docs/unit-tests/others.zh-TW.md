# 其他玩家（`core/others`）

## OthersNewsTest

AI 會聽到其他玩家的什麼事，以及這對它的工作有什麼影響。

| 測試 | 檢查什麼 |
|---|---|
| `withoutNewsNothingIsToldOrRefused` | 沒有事發生時，沒有事件，也不拒絕呼叫 |
| `aMatterIsToldOnce` | 要 AI 決定的事說一次，附上提示 |
| `callsFromBeforeTheAiKnewAreRefused` | 說出之後，AI 還沒想過之前送出的呼叫都拒絕 |
| `longWorkDoesNotBeginBeforeTheAiKnows` | AI 還不知道時，長工作不會開始；原因裡有那個事件，同樣的呼叫再送一次就會開始 |
| `anErrorOfWorkThatHasWoundUpSaysWhy` | 錯誤不附事件，所以寫在原因裡 |
| `whatIsOverIsToldOnlyWhenWorkHasEndedForIt` | 已經過去的不說，除非有工作因此結束；也會回答 AI 是不是還會聽到 |
| `workThatEndsForSomethingElseNeedsNoExplanation` | 工作先因為別的事結束時，已經過去的不再說，還在繼續的照樣說 |
| `howItGoesOnIsToldOnlyAsLongAsTheAiDoesNotKnow` | AI 知道之前，事件寫的是最新的情形；之後不再說 |
| `deathsAreOnlyTold` | 有人死亡只是通知，不拒絕呼叫，也不讓工作結束 |
| `onlyTheLastDeathOfEachIsTold` | 每個玩家只說最後一次死亡 |
| `anAiThatConnectsHearsOnlyOfWhatStillGoesOn` | AI 連上之前誰死了、來了或走了，都不告訴它，已經過去的也不說；還在繼續的會說 |
| `whoComesAndGoesIsOnlyToldUnlessItChangesBack` | 有人進出遊戲也是；到那時已經變回原樣的不說 |
| `inAnotherWorldNothingOfItCounts` | 離開世界後全部忘掉 |

## BedtimeTest

有人上床時，什麼時候要說。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstToGoToBedIsTold` | 第一個上床的人，寫出名字、幾個人在睡、要幾個人 |
| `whoseNameIsNotKnownIsToldWithoutOne` | 玩家看不到他時不寫名字 |
| `whoGetsUpAndLiesDownAgainInTheSameNightIsNotToldAgain` | 同一個晚上起床又躺下不再說，睡的人比那晚之前都多才再說 |
| `whoWaitsAgainIsToldWhenTheAiHasNotHeardOfThemBefore` | 但第一次還沒說到、就已經沒人在等的話，再有人等時會說 |
| `whoStillWaitsWhenThePlayerGetsUpIsToldThen` | 玩家自己躺在床上時不會問，這時上床的人等玩家起床才說；已經沒有人在等就不說 |
| `inTheMorningNobodyIsNews` | 到了早上，就不再說誰睡過 |
| `theNextNightIsToldAgain` | 每個晚上重新算 |
| `itIsOverWhenAllAreUpOrTheNightHasPassed` | 沒有人躺在床上，或已經早上時，就算過去了 |

## AssaultsTest

有人被攻擊時，什麼時候要說。

| 測試 | 檢查什麼 |
|---|---|
| `aFightIsToldOnceAndNotWithEachHit` | 一場戰鬥說一次 |
| `afterAWhileWithoutAHitTheNextOneIsAnotherFight` | 15 秒沒有被打之後，再被打就是另一場戰鬥 |
| `whoIsDeadOrGoneCanBeAttackedAnew` | 死過之後再被打，就是另一場戰鬥 |
| `aFightFarAwayIsNotTold` | 離玩家超過 32 格時不說 |
| `saysWhoIsAttackedByWhatAndWhere` | 寫出名字、生物、位置、血量，以及能幫忙的工具 |
