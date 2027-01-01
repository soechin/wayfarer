# 釣魚（`core/fishing`）

## FishRulesTest

用哪一支釣竿、AI 可以要求釣幾次，以及錯誤怎麼說。

| 測試 | 檢查什麼 |
|---|---|
| `aCountOfOneTo64IsFine` | 可以要求釣 1 到 64 次，也可以不寫 |
| `anyOtherCountIsRefused` | 0 和 65 會拒絕 |
| `withoutARodThereIsNoFishing` | 沒有釣竿會拒絕，提示會說怎麼合成 |
| `theRodInHandIsTaken` | 一樣的釣竿有好幾支時，用手上的 |
| `otherwiseTheFirstOne` | 手上沒有時，用第一支 |
| `theOneWithTheMostEnchantmentsComesFirst` | 用附魔最多的，就算手上拿的是另一支 |
| `anEnchantedOneKeepsItsLastUses` | 有附魔的釣竿剩 10 次時留著等修理，剩 11 次時還能用 |
| `noRodIsUsedUntilItBreaks` | 普通釣竿剩 5 次時不用，因為浮標勾到生物時會消耗這麼多；剩 6 次時還能用。全部都快壞時會拒絕 |
| `oneThatDoesNotWearOutIsTaken` | 不會損壞的釣竿隨時能用 |
| `saysWhyNoCastIsPossible` | 沒有站穩、沒有水，以及不一定拋得進水裡時的錯誤 |
| `saysWhereTheBobberIsInstead` | 浮標落在方塊上或勾到生物時的錯誤 |

## BobberTest

浮標怎麼飛，用來決定拋的時候玩家要看哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `aLevelCastStartsAheadOfTheEyes` | 拋出時從哪裡開始、有多快 |
| `aSteepLookCastsNoSteeperThanVanilla` | 往正下方或正上方看時，拋出的角度不會比原版允許的更陡 |
| `chanceMakesItFasterOrSlower` | 隨機會讓速度差多少 |
| `itFallsAndSlowsDownInEveryTick` | 每一刻下墜多少、變慢多少 |
| `itFloatsOnForAWhile` | 浮標進到水裡後還會漂多遠 |
| `thePitchGetsItToTheWater` | 在平坦的岸邊，3 到 12 格外的水都拋得到，誤差在半格以內 |
| `alsoFromHighAbove` | 水在下方 12 格、距離 5 到 12 格時也一樣 |
| `nearerWaterNeedsALookFurtherDown` | 水越近，玩家要看得越低 |

## CastProgressTest

從拋出到收回，每一刻要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `castsWaitsForABiteAndReelsIn` | 拋出、等待、上鉤時收線，線收回後結束 |
| `aBiteMayTakeLong` | 浮標浮著時，等多久都可以 |
| `theKeyIsPressedAgainOnlyUntilItWorks` | 按鍵按成功之前會一直試，成功後不會再按，因為再按會有相反的效果 |
| `reelsInAlsoWhenTheBiteIsOver` | 魚在這時跑掉了，還是會收線 |
| `aLineThatIsOutAlreadyIsNotCastAgain` | 一開始線就在水裡時，直接用 |
| `aLineCanComeInByItselfWhileItIsReeledIn` | 還沒按鍵線就不見了，也算收回 |
| `whatTheBobberCatchesOnTheWayIsReeledIn` | 浮標勾到生物時會收回，並知道原因 |
| `aBobberThatStaysOnABlockIsReeledIn` | 浮標落在方塊上超過 10 刻時也會收回 |
| `alsoWhenItIsNotAlwaysSeenToLieThere` | 這幾刻不一定要連續 |
| `oneThatOnlyTouchesItIsNot` | 浮標進到水裡後，會重新計算 |
| `aBobberThatDoesNotComeDownIsReeledIn` | 過了 5 秒，浮標既不在水裡也不在方塊上，就會收回 |
| `oneThatWasInTheWaterMayBob` | 進過水裡的浮標，不必每一刻都在水裡 |
| `reelsInWhenItIsTime` | 該結束呼叫時，沒有魚上鉤也會收線 |
| `aLineThatIsGoneEndsIt` | 沒有人收線，浮標卻不見了，就結束 |
| `aPlayerWhoCannotPressTheKeyEndsIt` | 玩家太久不能拋竿就結束 |
| `alsoWhenTheLineIsOut` | 太久不能收線也一樣；上鉤之前等的時間不算 |
| `aServerThatDoesNotCastEndsIt` | 點擊後一直沒有浮標就結束 |
| `oneThatDoesNotReelInDoesToo` | 點擊後浮標一直還在也結束 |
| `theLongestCastIsOutWithinItsTicks` | 最慢的拋竿，剛好在自己說的最長時間結束 |
| `theLongestPullEndsWithinItsTicks` | 最慢的收線也是 |

## CatchesTest

回傳內容和錯誤怎麼說釣到的東西。

| 測試 | 檢查什麼 |
|---|---|
| `catchesOfAKindAreCountedTogether` | 每種一行；一次釣到 10 個墨囊算一次 |
| `whatThePlayerDoesNotHaveIsToldForEach` | 掉在某處的有 `pos`，不見的有 `lost=true` |
| `theReplySaysWhyItEndedEarly` | `stopped` 會說為什麼比要求的少 |
| `aRodThatDoesNotWearOutHasNoUses` | 釣竿不會損壞時省略 `uses` |
| `theReplySaysWhereThereIsNoTreasure` | 只有在沒有寶藏的水裡才寫 `treasure=false` |
| `anErrorTellsWhatWasCaughtBefore` | 錯誤會列出之前釣到的東西 |
| `itAlsoTellsWhatIsStillOnItsWay` | 被打斷時玩家還沒拿到的東西有 `coming=true` |
| `withoutACatchItStaysAsItIs` | 什麼都沒釣到時，就是原本的錯誤 |

## FishProgressTest

要不要再拋一次。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnUntilThereAreEnough` | 釣到要求的次數才停 |
| `enoughIsNotStoppedByAnythingElse` | 次數夠了就沒有 `stopped`，就算時間到了、釣竿也用完了 |
| `castsNoMoreWhenTheTimeIsNearlyUp` | 來不及收回時，不再拋 |
| `withoutRoomItDoesNotBegin` | 沒有空格會拒絕 |
| `norGoOn` | 最後一格被釣到的東西占用時，以 `inventory_full` 結束 |
| `withoutARodItDoesNotBegin` | 沒有可以用的釣竿會拒絕 |
| `norGoOnWithoutOne` | 最後一支釣竿在途中用完時，以 `no_rod` 結束 |
| `theLineComesInWhileThereIsTimeToAnswer` | 從什麼時候開始，還在水裡的線必須收回 |
| `theLongestCourseEndsWithinTheMostTicks` | 最後一次拋竿、收線和追蹤釣到的東西，合起來不超過 140 秒 |
| `whenSomethingHasHappenedTheLineComesInAndIsNotCastAgain` | 該收尾時馬上收線，回傳會說先決定什麼 |
