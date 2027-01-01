# 放置方塊（`core/placing`）

## PlaceRulesTest

方塊可以放在哪裡，以及不能放時的原因。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockThatFitsMayBePlaced` | 原版放得下的就可以放 |
| `aPlaceThatIsTakenIsRefused` | 那裡有別的方塊就不行；原因會寫出是什麼 |
| `aPlaceOutsideTheWorldIsRefused` | 世界外面不行 |
| `aBlockGoesWhereThePlayerStandsOnceTheyJump` | 玩家站的那一格，跳起來能讓開就可以放 |
| `aPlaceThatThePlayerIsOnlyPartlyInIsRefused` | 身體中心不在那一格上方時拒絕 |
| `theHintLeadsOutOfAPlaceThatThePlayerIsPartlyInAndElseToAnother` | 這時的提示是用 goto 走出那一格；其他原因的提示都是換一個位置 |
| `aJumpThatIsTooLowIsRefused` | 跳起來也讓不開時拒絕 |
| `aJumpIntoSomethingIsRefused` | 會跳進上方的東西時拒絕，原因會寫出是什麼 |
| `aJumpOntoABlockThatIsNoFloorIsRefused` | 會落在不該站的方塊上時拒絕 |
| `aBlockThatDoesNotHoldIsRefused` | 放不住的位置不行 |
| `whatIsInTheWayOfTheOtherHalfIsNamedWithWhatToDo` | 床或門的另一半被擋住時也不行；原因會說出是什麼，提示會說床要怎麼轉向、門要多大的空位 |
| `theHintIsAboutTheReasonThatIsTold` | 先遇到別的原因時，提示講的是那個原因 |
| `aChestThatCannotJoinTheOneBesideItIsToldHowItStaysSingle` | 看不到旁邊箱子的側面時，原因會說那個箱子在哪裡；提示保留原本要求的擺法，再加上 `type=single` |
| `aBlockThatWouldHurtThePlayerIsRefused` | 玩家在那一格裡、而方塊會傷到玩家時拒絕，原因會寫出是什麼 |
| `aMobInThePlaceMayGoAway` | 有生物站在那裡，不構成拒絕的原因 |
| `aBlockGoesWhereThePlayerSeesItsPlaceFromTheEdge` | 只有從邊緣才看得到的位置可以放 |
| `leaningOutIntoSomethingIsRefused` | 探出去會碰到別的東西時拒絕，原因會寫出是什麼 |
| `aBlockThatThePlayerWouldLeanIntoIsRefused` | 身體會擋住要放的方塊時拒絕 |
| `aFloorThatWouldGiveWayIsRefused` | 會讓腳下的地板掉下去就不行；原因會寫出是哪個方塊；同時有東西會掉到玩家身上時，也先回傳這個原因 |
| `whatWouldFallOnThePlayerIsRefused` | 會有東西掉到玩家身上就不行；原因會寫出是什麼 |
| `aJumpAndLeaningOutAreNoReasonToLetSomethingFall` | 要跳起來或探出邊緣時，也一樣會拒絕 |
| `theFirstRuleThatAppliesIsTheReason` | 同時符合好幾條時，原因是上面順序中的第一條 |

## CarriedBlocksTest

玩家沒有帶那種方塊時，告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `namesWhatThereIsInstead` | 列出帶著哪些方塊，以及各有幾個 |
| `saysWhenThereIsNoBlockAtAll` | 什麼方塊都沒有時，會直接說明 |
| `pointsToUseForWhatNoItemPlaces` | 要放水、熔岩、火，或拿它們的物品來放時，提示改用 `use`；其他方塊用平常的提示 |
| `whoCanTakeEveryBlockIsToldThatThereIsNoneOfThatName` | 創造模式寫錯 id 時算參數錯誤；要放水時提示改用 `use` |
| `aFullInventoryIsToldWithTheNextStep` | 新方塊沒有空位可放時，下一步是丟掉東西 |
| `asManyAsOneLikesIsNoNumber` | 到了上限就寫 `unlimited`，不到就寫數字 |

## WantedBlockTest

AI 怎麼指定方塊的擺法，做不到時又會看到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `readsABlockAsInCommands` | 只有 id、或帶屬性都讀得懂，有沒有 `minecraft:`、空格和大寫都可以 |
| `doesNotReadWhatIsWrittenInAnotherWay` | 其他寫法不算方塊 |
| `matchesOnlyByWhatItNames` | 只有指定的屬性必須符合 |
| `tellsOnlyWhatItNames` | 只列出指定的屬性，值是實際的值 |
| `saysThatABlockHasNoSuchProperty` | 方塊沒有的屬性會指出來，並列出它有哪些 |
| `aPropertyThatTheBlockHasIsKnown` | 方塊有的屬性不會被指出來 |
| `listsWhatThereIsToChooseFrom` | 列出能放成哪些樣子，每種只列一次 |
| `saysWhenThereIsNothingToChooseFrom` | 只在別的位置才有的屬性（例如牆上的火把），會說明這裡沒有 |
| `saysWhatTheItemWouldBecomeInstead` | 指定了一種物品能放成的其中一種方塊，但在那裡會變成另一種時，原因會寫出兩種 |
