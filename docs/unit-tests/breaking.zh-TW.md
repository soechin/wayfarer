# 破壞方塊（`core/breaking`）

## BreakRulesTest

哪些方塊可以破壞，以及不能破壞時的原因。

| 測試 | 檢查什麼 |
|---|---|
| `blocksWithNothingAroundMayBeBroken` | 周圍沒有特別的東西，就可以破壞 |
| `blocksWithoutWhichThePlayerWouldFallWithOthersStay` | 少了它，腳下的礫石之類會跟著玩家一起掉的方塊不破壞，原因會寫出是哪個方塊 |
| `blocksWithoutWhichThePlayerWouldFallBadlyStay` | 少了它玩家會掉得不安全的方塊也不破壞，原因會寫出怎麼不安全 |
| `blocksThatHoldBackAFluidStay` | 裡面或旁邊有水或熔岩的不破壞；原因會寫出是哪一種 |
| `blocksThatKeepSomethingFromFallingOnThePlayerStay` | 破壞後會有東西掉到玩家身上的不破壞；原因會寫出是什麼 |
| `whoIsBuriedMayDigAlthoughMoreFalls` | 玩家卡在那個方塊裡時例外：就算會有更多東西掉下來，也可以破壞 |
| `theFirstRuleThatAppliesIsTheReason` | 同時符合好幾條時，原因是上面順序中的第一條 |
| `theHintIsAnotherPlaceToStandWhereThatHelps` | 會掉得不安全時，提示是用 goto 走下去、不行才用 make_path，或站到方塊旁邊；會有東西掉到玩家身上時，是站到它不會掉到的地方；有水或熔岩時，用原本的提示 |

## ToolChoiceTest

用帶著的哪一樣東西破壞。

| 測試 | 檢查什麼 |
|---|---|
| `theFastestIsTaken` | 同一種工具，選最快的 |
| `theWrongToolIsNotTakenHoweverFast` | 等級不夠的工具，只要有夠格的就不選，再快也一樣；也不會因此不用較慢的工具 |
| `theWrongToolIsTakenWhenThereIsNoRightOne` | 沒有夠格的工具時，還是會用它 |
| `aToolThatIsNoFasterThanTheHandIsSpared` | 不會損耗的東西一樣快時，不用工具 |
| `anOrdinaryToolIsTakenAlthoughAPreciousOneIsFaster` | 先用普通工具，再用珍貴的 |
| `silkTouchAndNearlyBrokenToolsAreTakenOnlyWhenNotEvenTheHandWillDo` | 先用手，再用絲綢之觸，最後才用快壞的好工具 |
| `aWeaponIsTakenOnlyWhenNotEvenTheHandWillDo` | 先用手，再用武器；普通的武器先，珍貴的後，兩者都在絲綢之觸前面 |
| `aBetterToolIsTakenWhenTheOthersWouldTakeTooLong` | 會超過時間上限的工具排在所有工具後面 |
| `ofEqualSlotsTheOneInHandIsKept` | 都一樣時，選已經在手上的 |
| `ofEqualSlotsNotInHandTheFirstIsTaken` | 否則選第一個；破壞不了這個方塊的不算 |
| `ofThoseThatTheAiHasChosenThePlainestIsTaken` | AI 指定時，先輪到的比快的優先；破壞不了方塊的還是不選 |
| `ofThoseThatTheAiHasChosenAPlainOneIsSparedAsWell` | 但快壞的好工具還是先省著，這點更優先 |
| `noSlotWillDo` | 沒有一格可用時回傳 -1 |
| `aToolIsSparedForItsMaterialAndForSilkTouch` | 絲綢之觸比珍貴的材質優先算；其他附魔不算 |
| `whatLosesMoreThanOneUseForABlockIsAWeapon` | 破壞一個方塊扣 2 點耐久的就算武器，不管材質珍不珍貴；絲綢之觸優先算 |
| `aToolIsSparedMostOfAllWhenItIsToBeRepaired` | 好工具快壞時，這點比絲綢之觸和材質優先算 |
| `theBlockDropsSomethingOnlyWithTheRightTool` | 方塊會不會掉東西，看有沒有帶夠好的工具 |
| `aGoodToolThatIsAboutToBreakIsToldOnlyWhenNothingElseWillDo` | 沒有別的夠好的工具時，才說只剩值得修的那一把 |

## ToolWishTest

AI 用種類、附魔或兩者指定的是哪一把工具。

| 測試 | 檢查什麼 |
|---|---|
| `leftOutItIsAnyTool` | 種類和附魔都沒給時，什麼物品都符合 |
| `theKindHasToBeTheSame` | 給了種類時，只有那一種符合，id 前面有沒有 `minecraft:` 都一樣 |
| `theEnchantmentAloneWillDo` | 只給附魔時，有這個附魔的任何工具都符合 |
| `bothHaveToFit` | 兩個都給時，工具要兩項都符合 |
| `ofThoseThatItIsForThePlainestGoesFirst` | 挖指定要用它挖的方塊時，附魔最少的先用；沒有指定時不分先後 |
| `whatIsInTheWayIsDugWithAPlainOneAndNotWithAnEnchantedOne` | 挖其他方塊時，什麼工具都可以用；指定的那種沒有附魔就比別的先用，有附魔就比別的後用 |
| `itIsToldAsItWasAskedFor` | 錯誤裡怎麼稱呼它，例如 `tool with silk_touch` |

## ToolRulesTest

AI 指定的工具不能用時，錯誤怎麼寫；以及沒用夠好的工具就破壞方塊時，回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsNoToolIsRefused` | 木棒不是工具 |
| `forAToolThatIsNotCarriedThoseAreNamedThatAre` | 身上沒有那種工具時，列出身上有的，寫出還能用幾次和附魔 |
| `whoCarriesNoToolAtAllIsToldSo` | 一把工具都沒有時，就這樣寫 |
| `aToolThatGetsNothingOutOfTheBlockIsRefusedWithTheOneItTakes` | 工具不夠好時，知道的話就寫出最簡單的夠好的工具 |
| `whatABlockThatIsGoneWouldHaveTakenIsTold` | 方塊沒了又什麼都沒掉時，知道的話就寫出最簡單的夠好的工具 |
| `aToolThatBreaksNothingIsRefused` | 破壞不了方塊的工具會拒絕 |

## BreakProgressTest

破壞方塊時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockTakesAsManyTicksAsItsPartsRoundedUp` | 由每個 tick 破壞多少，算出要幾個 tick |
| `blocksThatTakeLongerThanTheLimitAreTooSlow` | 超過時間上限的方塊不會開始 |
| `aBlockIsBrokenOnceTheServerConfirmsIt` | 敲到方塊不見，再等伺服器；伺服器回應後才算破壞 |
| `laterChangesDoNotDelayTheConfirmation` | 只等破壞方塊的那一次變更，不等後來的 |
| `hitsThatKeepMissingEndIt` | 一直打不到方塊，太久就結束 |
| `oneHitStartsTheWaitForMissesAgain` | 打到一次就重新計時 |
| `remembersThatThePlayerHadToLeaveOff` | 記得玩家曾經被迫停手 |
| `toLeaveOffAfterTheLastHitChangesNothing` | 最後一下之後才停手就沒關係 |
| `hittingForTooLongEndsIt` | 時間上限內沒破壞就結束 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應就結束 |
| `aBlockTheServerBreaksLaterIsBroken` | 方塊回來後又不見，算破壞 |
| `aBlockTheServerPutsBackForGoodIsNotBroken` | 方塊回來後一直在，不算破壞 |
| `aServerMayPutTheBlockBackBeforeTheNextTick` | 在下一個 tick 之前就回來的方塊也一樣會等，不會再敲 |
| `anEarlyEndTellsOfALastHitWithoutAnAnswer` | 中途被打斷時，回傳會寫出伺服器還沒回應的最後一下 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

## DropsTest

比較動作前後附近的物品，看掉了什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aNewItemIsADrop` | 新出現的物品有一行，寫出現在的位置 |
| `whatLayThereBeforeIsNoDrop` | 原本就在的物品，數量和位置都不算 |
| `countsADropThatWentIntoAnItemLyingThereBefore` | 併進舊物品的掉落物，只算多出來的 |
| `whatIsPickedUpIsNotListed` | 玩家撿走的，不列在還在地上的裡面 |
| `namesEveryPlaceOfAKindOnce` | 同種物品共用一行，每一格只寫一次 |
| `aLineOfItsOwnTellsKindNumberAndPlaces` | `mine` 等工具用的那一行，寫出種類、數量和位置 |
| `thoseWithDifferentReasonsAreInDifferentLines` | 同種物品沒撿的原因不同時，每個原因一行 |
| `whatHasBurntIsToldApartFromWhatWasPickedUp` | 最後看到時在熔岩或火裡的，等到能確定不是玩家撿走後，另外寫一行並說明原因 |
| `whatIsGoneMayBeInTheInventoryALittleLater` | 物品不見之後會多等幾個 tick，等背包顯示撿到了 |
| `whatThePlayerCatchesOverLavaHasNotBurnt` | 在熔岩上方消失、但背包裡多出來的，是撿到了；其餘的才算燒掉 |
| `whatIsAboutToBurnButStillThereHasNotBurnt` | 只要還在，就照樣寫位置 |

## AftermathTest

方塊不見後，要等多久才算沒有東西會再掉下來。

| 測試 | 檢查什麼 |
|---|---|
| `itIsOverWhenNothingHasComeForAWhile` | 會等幾個 tick，看有沒有晚到的 |
| `waitsWhileThereIsMoreToCome` | 還有東西在脫落時不算結束；之後再等一次晚到的物品 |
| `waitsUntilThePlayerHasLanded` | 玩家還在往下掉時不算結束 |
| `doesNotWaitLongerForWhatNeverEnds` | 但不會等超過時間上限 |
