# 合成（`core/crafting`）

## RecipeTest

一種物品用哪個配方，材料都不夠時又告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aCraftThatMakesSeveralIsDoneAsOftenAsItTakes` | 要做幾份，不足一份算一份 |
| `aRecipeWithoutACraftingTableComesFirst` | 兩個配方的材料都夠時，用不需要工作台的 |
| `aRecipeWithTooLittleForAllCraftsIsNotTaken` | 材料要夠做完每一份，不是只夠第一份 |
| `thereIsNoRecipeToTakeWithoutEnough` | 每個配方的材料都不夠時，一個都不用 |
| `whatIsMissingIsCountedForAllCrafts` | 每種材料都寫出全部做完要幾個、玩家帶著幾個 |
| `whatEachCraftGivesBackIsCountedOnce` | 上一份會做出來給下一份用的東西，例如要複製的鍛造模板，只算一次 |
| `onlyWhatMakesMoreOfTheSameItemCopiesIt` | 配方要用掉一種物品又做出更多個，才算複製 |
| `whatIsDyedAlreadyMakesNothing` | 身上有紅色束口袋時，不能再染一個紅的 |
| `whatTheFirstCraftHasDyedMakesNothingInTheNext` | 也不能一次染兩個 |
| `anotherRecipeAlwaysMakesSomething` | 複製物品的配方，以及不會用掉同一種物品的配方，都不受這兩點限制 |
| `everyRecipeIsNamedWhenNoneHasEnough` | 有好幾個配方的物品，會全部列出 |
| `anIngredientOfAFewItemsNamesThemAll` | 三種以內的物品全部寫出 |
| `anIngredientOfManyItemsIsNamedByItsTag` | 超過三種就寫標籤，再舉一種當例子 |
| `anIngredientOfManyItemsWithoutATagNamesOne` | 沒有標籤時，寫出其中一種和其他還有幾種 |

## CraftProgressTest

合成時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `everyCraftIsLaidOutAndTakenOnce` | 擺好材料、拿出成品、等伺服器，再做下一份，直到全部做完 |
| `withoutRoomForOneAsManyAsPossibleAreLaidOutAndTakenAtOnce` | 一份做出來的放不下時，會盡量擺出最多份，再一次拿出放得下的那幾份；下一份又是單獨擺 |
| `withoutRoomForAnyOfThemItEnds` | 這樣還是放不下時就結束 |
| `whereNoSecondOneComesThereAreNoMaterialsForIt` | 伺服器一秒內沒有擺出第二份時也會結束 |
| `aCraftingTableIsOpenedFirst` | 需要工作台時，先點它，等它打開才做第一份 |
| `aGridThatCannotBeUsedEndsIt` | 被畫面或別的東西擋著，總共太久就結束，兩份之間的等待也算 |
| `aScreenOfThePlayerHoldsUpOnlyTheNextCraft` | 玩家打開畫面時，已經開始的那一份會做完，下一份再等；儲物箱也一樣 |
| `aClosedCraftingTableEndsIt` | 工作台太早關掉就結束 |
| `aCraftingTableThatClosesBeforeTheRecipeIsLaidOutEndsIt` | 配方還沒擺上去就關掉也一樣 |
| `anotherContainerEndsTheCraftThatHasBegun` | 不用工作台時，玩家在做一份的途中打開儲物箱就結束 |
| `whatWasTakenBeforeTheCraftingTableClosedCounts` | 在那之前已經拿出來的算做好 |
| `whatIsNotThereWhenTheCraftingTableClosesDoesNotCount` | 玩家身上沒有的話就不算 |
| `whatIsStillPutAwayIsWaitedFor` | 會等到合成格裡和滑鼠上都沒有東西，玩家已經拿到成品時也一樣 |
| `whatHasNoRoomAnyMoreIsMadeAndEndsIt` | 有一部分放不下時，還是算做好，而且不再做下一份 |
| `whatHasNoRoomAnyMoreIsToldAlsoWhenTheCraftingTableCloses` | 工作台在那一刻關掉時也一樣 |
| `whatTheServerHasNotToldMayBeMade` | 已經請伺服器做、但它還沒回報的，不算做好，只算可能做了 |
| `whatTheServerTakesBackIsNotMade` | 伺服器回應後過一陣子還是沒有的，不算做好 |
| `anAnswerToSomethingElseIsWaitedOut` | 伺服器先改了別的東西時，例如撿到物品，會繼續等 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應就結束，每多一份就多等一些 |
| `aCraftingTableThatDoesNotOpenEndsIt` | 點了工作台卻一直沒打開時也一樣 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |
