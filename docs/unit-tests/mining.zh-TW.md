# 挖礦和砍樹（`core/mining`）

## LodeTest

哪些方塊是礦石或原木、哪些算同一種、會掉什麼。

| 測試 | 檢查什麼 |
|---|---|
| `anOreIsTheSameInDeepslate` | 石頭裡和深板岩裡的鐵礦算同一種，金礦是另一種 |
| `theLogsOfATreeAreOfOneKind` | 橡木原木屬於樹，掉的是自己；樺木原木是另一種 |
| `everyNaturalOreAndLogIsOne` | 開路時可以挖的每一種礦石和原木，以及地獄金礦、遠古遺骸和緋紅蕈柄，都可以挖 |
| `otherBlocksAreNone` | 石頭、鐵原礦方塊、木材、剝皮的原木、蘑菇柄之類的不行 |
| `itGivesWhatIsInItOrWithSilkTouchItself` | 鑽石礦給鑽石或自己，不給鵝卵石 |

## VeinTest

哪些方塊屬於同一條礦脈或同一棵樹。

| 測試 | 檢查什麼 |
|---|---|
| `blocksThatTouchAtASideAnEdgeOrACornerAreConnected` | 一面、一邊或一角碰到的算在一起，隔了一格的不算 |
| `theNamedBlockComesFirstAndThenTheNearestSteps` | 從指定的那一塊往外列 |
| `thereIsAMostThatIsTaken` | 最多算 256 塊 |
| `whatBelongedToItCountsAlthoughItIsNoLongerConnected` | 上一條礦脈剩下的方塊，中間的挖掉後，還是算在一起 |

## MineRulesTest

哪些在挖第一塊之前就拒絕、哪些留在原地，以及錯誤怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `onlyOresAndLogsAreMined` | 用位置指定石頭會被拒絕，提示寫出只給 `block` 的呼叫方式，以及 `break_block` |
| `logsWithoutLeavesAreLeftAlone` | 沒有樹葉的原木會被拒絕，因為可能是建築 |
| `oreIsNotWastedAndTheToolItNeedsIsNamed` | 帶的東西都挖不出礦石的掉落物時拒絕；知道要用哪種鎬子時會寫出來 |
| `aGoodToolThatIsAboutToBreakIsKept` | 只剩值得修的工具挖得出來時拒絕 |
| `thereMustBeRoomForWhatDrops` | 物品欄放不下時拒絕 |
| `nobodyMinesInWater` | 在水裡時拒絕 |
| `whatWouldFallIntoLavaStays` | 熔岩上方的礦石要留著，其他的不用 |
| `aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelp` | 原木太高時，原因會寫出玩家有沒有帶可以墊腳的方塊 |

## WayInTest

去挖礦的路從哪裡開始。

| 測試 | 檢查什麼 |
|---|---|
| `itBeginsWhereTheRockIsNearestToTheTarget` | 在平地上，先朝礦石走，走到不能再少挖為止 |
| `itBeginsWhereThePlayerIsWhenAWalkBringsThemNoNearer` | 礦石就在正下方時，留在原地 |
| `aLongWalkForOneBlockLessIsNotWorthIt` | 走過去比多挖那幾步快時，才走到比較近的地方 |
| `whoCanWalkNowhereBeginsWhereTheyAre` | 哪裡都走不到時，從原地開始 |

## MineProgressTest

什麼時候不再挖下一塊。

| 測試 | 檢查什麼 |
|---|---|
| `itGoesOnWhileThereIsATimeAToolAndRoom` | 有時間、有工具、放得下，就繼續 |
| `theLastTickIsTold` | 全部都要結束的那一刻會說出來 |
| `noBlockIsBegunLate` | 42 秒後不再開始挖 |
| `aBlockThatWouldTakeTooLongEndsTheCall` | 剩下的時間（到 55 秒為止）不夠挖的那一塊不會開始挖，之後的也不會 |
| `itStopsWithoutAToolThatMakesItDrop` | 沒有夠好的工具時停下 |
| `itStopsBeforeAGoodToolBreaks` | 只剩快壞又值得修的工具時停下 |
| `itStopsWithoutRoom` | 物品欄滿了就停下 |
| `itStopsWhenOneThingAfterAnotherGoesWrong` | 連續失敗三次就停下；中間成功一次就重新算 |

## MineReportTest

回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `allOfItIsMined` | 全部挖掉時，沒有 `left` 也沒有 `stopped` |
| `whatIsLeftIsListedByReason` | 留下的方塊按原因分行 |
| `theTorchesAreCounted` | 有插火把時才有 `torches` |
| `onlyTheFirstOfManyPlacesAreListed` | 最多列 6 個位置；`got none=true`、`stopped` 和 `drops` 在該出現時才有 |
| `withoutASingleBlockItIsAnErrorWithWhatKeptIt` | 一塊都沒挖到時，錯誤寫出第一個有原因的方塊為什麼留下；都沒有原因時，寫出為什麼結束 |
| `whenOnlyTheTimeIsOverItTellsHowFarItIsAndToGoOn` | 還沒挖到第一塊時間就到時，說還能試的最近一塊有多遠，並請 AI 用同樣的位置再呼叫 |
| `whatWouldEndInTheSameWayAgainIsNotTriedAgain` | 原因不會改變時（例如岩漿），下一步直接換一塊 |
| `anErrorTellsHowManyAreMined` | 暫停的錯誤會寫出挖了幾塊 |

## GatherRulesTest

AI 沒有指定位置時，會採集哪些地面和岩石。

| 測試 | 檢查什麼 |
|---|---|
| `groundAndRockAreGathered` | 石頭、深板岩、泥土、沙子、礫石、黏土之類的會採集 |
| `oreAndTreesTakeThePlaceOfABlock` | 礦石和原木的提示是先找到一塊，再指定它的位置 |
| `otherBlocksAndThoseThatDropNothingAreNotGathered` | 其他方塊，以及沒有絲綢之觸就什麼都不掉的，會拒絕，提示寫出 `break_block` |
| `whatDropsTheSameIsTakenTogether` | 泥土、草方塊、灰壤和菌絲土一起採，石頭只有自己 |
| `forWhatRockDropsTheRockIsNamed` | 寫鵝卵石時提示寫出石頭，寫深板岩鵝卵石時寫出深板岩 |

## GatherReportTest

採集地面或岩石之後，回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aWholeStackNeedsNoReason` | 挖滿 64 塊時沒有 `stopped` |
| `whatLiesThereIsListedAndSoIsThatNothingCameIn` | `drops`、`got none=true` 和 `stopped` 在該出現時才有 |
| `whenThereAreTooFewItTellsWhereToGoForMore` | 找得到時，`nearest` 和 `dist` 寫出旁邊還有這種方塊的最近位置 |
| `withoutASingleBlockItIsAnErrorWithTheNextStep` | 一塊都沒挖到時，錯誤寫出最近的位置和怎麼過去，或寫沒有這種地方；其他情況寫為什麼結束 |
| `anErrorTellsHowManyAreMined` | 暫停的錯誤會寫出挖了幾塊 |
