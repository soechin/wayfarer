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
| `onlyOresAndLogsAreMined` | 用位置指定石頭會被拒絕，提示寫出給 `block` 和 `count` 的呼叫方式，以及 `break_block` |
| `logsThatMayBeAPartOfABuildingAreLeftAlone` | 沒有樹葉的原木，以及碰到人蓋的東西的原木，都會被拒絕，並各自寫出下一步；樹不會 |
| `oreIsNotWastedAndTheToolItNeedsIsNamed` | 帶的東西都挖不出礦石的掉落物時拒絕；知道要用哪種鎬子時會寫出來 |
| `aGoodToolThatIsAboutToBreakIsKept` | 只剩值得修的工具挖得出來時拒絕；那是 AI 指定的工具裡唯一的一把時，錯誤會這樣寫 |
| `thereMustBeRoomForWhatDrops` | 物品欄放不下時拒絕 |
| `nobodyMinesInWater` | 在水裡時拒絕 |
| `whatWouldFallIntoLavaStays` | 熔岩上方的礦石要留著，其他的不用 |
| `aLogOutOfReachStaysAndTheReasonTellsWhetherBlocksWouldHelpOrTheWayIsMissing` | 原木太高時，原因會寫出多帶墊腳的方塊有沒有用，並舉泥土為例；泥土確實是會用來墊腳的方塊。連附近都到不了時，會寫出 `mine` 不走哪些路 |

## AmountTest

一次呼叫挖幾塊，以及少了對的工具時，回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `oneStackIsTheMost` | 可以要 1 到 64 塊；其他數字的錯誤會寫出這個範圍 |
| `itGoesOnUntilThereAreEnough` | 還不夠時就繼續，有沒有對的工具都一樣 |
| `withTheRightToolWhatWasBegunIsFinished` | 有對的工具時，礦脈、樹或那一排剩下的也會挖完，之後就不再挖 |
| `withoutItNotOneBlockMoreIsTaken` | 沒有對的工具時，剛好挖到要的數量就停 |
| `whatTheMissingToolCostsIsToldOnlyWhenOneIsMissing` | 寫出少了哪種工具；沒少工具時就沒有這段文字 |

## WayInTest

去挖礦的路從哪裡開始。

| 測試 | 檢查什麼 |
|---|---|
| `itBeginsWhereTheRockIsNearestToTheTarget` | 在平地上，先朝礦石走，走到不能再少挖為止 |
| `itBeginsWhereThePlayerIsWhenAWalkBringsThemNoNearer` | 礦石就在正下方時，留在原地 |
| `aLongWalkForOneBlockLessIsNotWorthIt` | 走過去比多挖那幾步快時，才走到比較近的地方 |
| `whoCanWalkNowhereBeginsWhereTheyAre` | 哪裡都走不到時，從原地開始 |

## TunnelTest

隧道的形狀，以及要不要繼續挖。

| 測試 | 檢查什麼 |
|---|---|
| `aRowIsThreeWideAndThreeHigh` | 下一排在正前方，寬 3 格，從地板往上高 3 格 |
| `theNextRowIsStraightAheadAndAtTheSameHeight` | 挖完一排，隧道往同一個方向前進一格 |
| `itCanLeadInFourDirectionsAndBeginBelowStairs` | 從一個位置可以往四個方向挖，也可以從階梯底下開始 |
| `itGoesOnThroughALittleOfSomethingElse` | 大部分是那種方塊的一排會挖，而且只有那種方塊才算數 |
| `itEndsWhereMostOfTheRowIsSomethingElse` | 大部分是別的方塊時不挖 |
| `itEndsWhereSomethingHasToStay` | 有一塊必須留著時不挖，挖到一半也一樣 |
| `itEndsWhereAPartOfTheFloorIsMissing` | 地板不完整時不挖 |
| `itDoesNotTakeAwayTheFloorOfACave` | 一排的上面兩層是山洞的地板時，不開始挖；只有最下面一層是，或地板底下還留著一層頂時，可以挖 |
| `itEndsWhereThereIsNothingToDig` | 全是空氣時算挖完了，不再挖 |
| `aRowThatWasBegunIsFinishedWhateverIsLeftOfIt` | 挖到一半的一排會挖完，剩下的是別的方塊也一樣 |
| `theKindIsCountedWhetherItMayBeDugOrNot` | 先數一排裡有幾塊那種方塊，再看其他條件 |
| `aStairNeedsAFloorAndRoomToComeDown` | 一階階梯要有地板，上面三格也不能有必須留著的方塊 |

## FaceTest

隧道從哪裡開始。

| 測試 | 檢查什麼 |
|---|---|
| `onFlatGroundStairsLeadStraightDownToAWholeRow` | 在平地上，從三階階梯底下開始，那裡的一排是完整的 |
| `aWallIsBetterWhenThePlayerIsThereSooner` | 走到牆邊比挖階梯快時，從牆上開始；否則從階梯底下 |
| `aWholeRowIsWorthMoreThanANearOne` | 完整的一排就算比較深，也優先於比較近但不完整的 |
| `withoutAWholeRowTheOneThatBringsTheMostIsTaken` | 沒有完整的一排時，選那種方塊最多的 |
| `stairsEndWhereSomethingHasToStay` | 階梯不會穿過必須留著的方塊 |
| `thereIsNoneWhereNothingOfTheKindMayBeDug` | 沒有那種方塊，或都不能挖時，就沒有這樣的地方 |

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
| `whenSomethingHasHappenedNoFurtherBlockIsBegun` | 該收尾時，挖下一塊之前就以 `event` 停下 |

## MineReportTest

回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `allOfItIsMined` | 全部挖掉時，沒有 `left` 也沒有 `stopped` |
| `whatIsLeftIsListedByReason` | 留下的方塊按原因分行 |
| `whenThereAreTooFewItSaysWhy` | 不到要的數量，又沒有可以再挖的時，`stopped` 是 `no_more` |
| `whenItHasEndedEarlyItSaysWhatToDoNext` | 每一種 `stopped` 的提示都說出下一步；只缺墊腳的方塊時，說要先去拿 |
| `whenThereAreEnoughWhatIsLeftNeedsNoReason` | 數量夠了時，有 `left`，沒有 `stopped` |
| `theTorchesAreCounted` | 有插火把時才有 `torches` |
| `onlyTheFirstOfManyPlacesAreListed` | 最多列 6 個位置；`got none=true`、`stopped` 和 `drops` 在該出現時才有 |
| `withoutASingleBlockItIsAnErrorWithWhatKeptIt` | 一塊都沒挖到時，錯誤寫出第一個有原因的方塊為什麼留下；都沒有原因時，寫出為什麼結束 |
| `whenOnlyTheTimeIsOverItTellsHowFarItIsAndToGoOn` | 還沒挖到第一塊時間就到時，說還能試的最近一塊有多遠，並請 AI 用同樣的位置再呼叫 |
| `whatWouldEndInTheSameWayAgainIsNotTriedAgain` | 原因不會改變時（例如岩漿），下一步直接換一塊 |
| `withoutAWayTheNextStepIsAToolThatFindsMoreWays` | 沒有路時，提示是先用 `goto` 走到方塊旁邊再呼叫一次；礦石的話，在 `goto` 之後還會寫 `make_path` |
| `whenOnlyBlocksToStandOnAreMissingTheNextStepIsToGetThem` | 只缺墊腳的方塊時，提示是先拿到 3 塊，再用同一塊原木呼叫一次 |
| `anErrorTellsHowManyAreMined` | 暫停的錯誤會寫出挖了幾塊 |

## GatherRulesTest

AI 沒有指定位置時，會為哪些地面和岩石挖隧道。

| 測試 | 檢查什麼 |
|---|---|
| `groundAndRockAreGathered` | 石頭、深板岩、泥土、沙子、礫石、黏土之類的會採集 |
| `oreAndTreesTakeThePlaceOfABlock` | 礦石和原木的提示是先找到一塊，再指定它的位置 |
| `otherBlocksAndThoseThatDropNothingAreNotGathered` | 其他方塊，以及無論如何都不掉東西的，會拒絕，提示寫出 `break_block` |
| `whatDropsOnlyWithSilkTouchTakesSuchATool` | 冰磚、藍冰、脆冰和伏聆塊有絲綢之觸時會採集；沒有時，提示寫出帶 `enchantment` 的呼叫 |
| `whatNeverDropsAnythingIsNotGatheredWithSilkTouchEither` | 粉雪之類的，有絲綢之觸也拒絕；其他方塊也一樣 |
| `whatDropsTheSameIsTakenTogether` | 泥土、草方塊、灰壤和菌絲土一起採，石頭只有自己 |
| `forWhatRockDropsTheRockIsNamed` | 寫鵝卵石時提示寫出石頭，寫深板岩鵝卵石時寫出深板岩 |

## GatherReportTest

挖地面或岩石之後，回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `enoughNeedNoReason` | 挖到要的數量或更多時，沒有 `stopped` |
| `whatLiesThereIsListedAndSoIsThatNothingCameIn` | `drops`、`got none=true`、`torches` 和 `stopped` 在該出現時才有 |
| `whatTheMissingToolCostsIsTold` | 少了對的工具時有 `slow`，寫在提示前面 |
| `whenThereAreTooFewItTellsWhereToGoForMore` | 找得到時，`nearest` 和 `dist` 寫出還可以挖這種方塊的最近位置 |
| `whenItHasEndedEarlyTheNextStepComesBeforeTheSameCall` | 其他每一種 `stopped` 的提示都先說要做什麼，再說用同樣的參數呼叫 |
| `withoutASingleBlockItIsAnErrorWithTheNextStep` | 一塊都沒挖到時，錯誤寫出最近的位置和怎麼過去，或寫沒有這種地方；其他情況寫為什麼結束 |
| `anErrorTellsHowManyAreMined` | 暫停的錯誤會寫出挖了幾塊 |
