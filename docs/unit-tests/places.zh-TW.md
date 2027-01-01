# 用過的地點（`core/places`）

## UsedPlacesTest

玩家用過哪些地點，以及怎麼告訴 AI。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAnyThereIsOnlyTheFirstLine` | 沒有任何地點時的回傳內容 |
| `eachPlaceSaysWhatThereIsToSayOfIt` | 儲物箱、工作方塊、床、傳送門和空的大型儲物箱各自的那一行 |
| `afterThoseNearbyComesAnEnderChestThatIsGoneAndThenWhatWasUsedLastElsewhere` | 各行的順序，以及別的維度的會寫出維度 |
| `theSameItemInSeveralSlotsIsCountedTogether` | 耐久度不同的工具也一起算 |
| `forItemsOnlyTheChestsWithThemAreToldAndOnlyThese` | 其他儲物箱和其他物品不列，哪裡都沒有的會寫出來 |
| `forKindsOnlyThesePlacesAreTold` | 其他地點不列，沒用過的種類會寫出來 |
| `chestStandsForEverythingThatKeepsThings` | 指定 `chest` 時木桶也算；指定 `trapped_chest` 時，木桶和一般儲物箱都不算 |
| `aKindIsAnIdOrHowItEnds` | 只從 `_` 後面開始算，反過來也不算 |
| `whatIsSeenLaterTakesThePlaceOfWhatWasThereBefore` | 不再列出之前裡面有什麼 |
| `bothHalvesOfALargeChestAreOnePlace` | 單個的變成大型的、打開另一半、少了一半時 |
| `theSamePositionInAnotherDimensionIsAnotherPlace` | 不會互相取代，也不會互相刪掉 |
| `ofAllEnderChestsOnlyTheLastOneIsTold` | 在別的維度也一樣；它不見後，由下一個接替 |
| `whatIsInTheEnderChestIsStillKnownWhenAnotherChestStandsThere` | 別的儲物箱不會取代它 |
| `onlyTheLastBedIsTheSpawn` | 前一張床還列著；用工作方塊不影響 |
| `whenTheSpawnIsLostTheBedIsStillKnown` | 只是沒有 `spawn` |
| `comingOutOfAPortalKeepsWhereItLeads` | 再穿過一次會更新，原地換成別的方塊就不留 |
| `ofTooManyTheOneUsedTheLongestAgoIsForgotten` | 第 501 個會取代最舊的 |
| `aReplyThatWouldBeTooLongTellsTheNearestAndHowManyAreLeftOut` | 並提示怎麼只列出一部分 |
| `aClockThatWasSetBackGivesNoTimeToCome` | `ago` 不會小於零 |
