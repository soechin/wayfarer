# 修理（`core/repairing`）

## AnvilRulesTest

放進鐵砧的是什麼、什麼時候不行、什麼時候不拿做出來的東西，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `anOrderNeedsSomethingToDo` | 要用掉的東西和名字都沒寫就拒絕，寫了一個就可以 |
| `aCountBelowOneIsRefused` | 0 會拒絕，1 不會 |
| `onlyABookIsChosenByAnEnchantment` | 不是用附魔書時寫了附魔就拒絕 |
| `aNameThatTheGameDoesNotAllowIsRefused` | 名字有遊戲會去掉的字元，或多了一個字元，都會拒絕 |
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `theMostEnchantedAndThenTheMostWornIsRepairedOutOfTheLargestStack` | 附魔更多但全新的劍不會動，改過名字的鐵錠也不會動 |
| `whatIsNotMeantStaysInTheInventory` | 磨損更多的鎬不會被拿去修，泥土不會被用掉，也不會被取名字 |
| `noMoreIsUsedThanItTakesOrIsThereOrIsAllowed` | 缺幾個四分之一就用幾個鐵錠，但不超過那一疊或 `count` 的數量 |
| `whatIsChangedGoesInFirst` | 先放劍再放鐵錠；命名牌單獨放 |
| `somethingThatLastsLessThanFourUsesIsRepairedOneByOne` | 這種東西一個鐵錠修好一次 |
| `whatIsNotWornIsNotRepaired` | 次數全滿的劍會拒絕 |
| `whatDoesNotFitIsRefused` | 拿泥土修劍會拒絕，把兩個不會磨損的東西合在一起也會拒絕 |
| `whatIsNotCarriedCannotBeUsedUp` | 原因會說缺的是鐵錠、第二把劍還是哪種附魔；有名字的不算 |
| `theBetterOfTwoIsKeptAndThePlainestIsUsedUp` | 三把劍裡留下附魔過的，用掉沒附魔、磨損最多的；附魔不同也不必選 |
| `theOneWithANameIsKept` | 改過名字的劍就算比較差也會留下；兩把都改過名字時不會合在一起 |
| `theOnlyKindOfBookIsUsed` | 兩本一樣的書不用選，改過名字的書不算 |
| `ofSeveralKindsOfBooksTheAiHasToSayWhich` | 原因會列出有哪些書，提示用第一本當例子；寫了附魔就放進對的那本，前面加上 `minecraft:` 也可以 |
| `ofBooksWithTheEnchantmentThePlainestIsUsed` | 三本都有這種附魔的書裡，放進去的是沒有別的附魔的那本 |
| `ofBooksThatAreAsPlainTheAiHasToSayWhich` | 同一種附魔有兩種等級時會拒絕並列出來；寫了等級就放進對的那本，沒有書是那個等級時拒絕 |
| `aBookCanBeNamedByAllThatItHolds` | 只寫一種附魔分不出是哪本書時，用逗號寫好幾種就可以 |
| `ofTwoBooksBothHaveTheEnchantment` | 把兩本書合在一起時，兩本都用附魔來選 |
| `whatHasNoNameYetIsNamedFirst` | 先用沒有名字的，再用叫別的名字的；會算出有幾個已經叫這個名字 |
| `whatHasTheNameAlreadyIsRefused` | 全部都已經叫這個名字時拒絕 |
| `theNameThatItHasStaysWithoutAnotherOne` | 告訴遊戲的是新名字，沒有的話是物品現在的名字，都沒有就是空的 |
| `whatIsTooExpensiveIsRefusedWithItsCost` | 原因會說要花幾級，提示會說怎麼改用另一件同種物品 |
| `aNameThatChangesNothingIsRefused` | 取的名字和物品原本的名稱一樣時拒絕，不一樣就可以 |
| `onlyMoreUsesOrOtherEnchantmentsAreAChange` | 不適合的書會拒絕，同時取名字也一樣；劍還是全新的時，合上另一把也會拒絕；多了附魔或次數才算有改變 |
| `twoBooksMakeABetterOneOrNothing` | 兩本書也一樣，書不會磨損 |
| `aLevelThatIsTooLowIsRefused` | 剛好夠花就可以，少一級就拒絕，創造模式除外。用掉好幾個時，提示才會提到 `count` |
| `theOfferTellsWhatComesOutAndWhatItTakes` | 不寫 `apply` 的回傳內容，修理和取名字各一個 |
| `theReplyTellsWhatWasDoneAndHowTheAnvilIs` | 做完之後的回傳內容，鐵砧和之前一樣、變舊，以及壞掉 |
| `whatComesOutNeedsRoom` | 沒有空位時的原因 |
| `anErrorAfterTakingItSaysWhatIsKnown` | 原因會說可能已經做了，以及哪個數字表示沒有；已經確認時說做出了什麼 |

## GrindstoneRulesTest

放進砂輪的是什麼、什麼時候不行、什麼時候不拿做出來的東西，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `theOneThatIsMissedLeastLosesItsEnchantments` | 有好幾把附魔過的劍時，放進去的是附魔最少、磨損最多的；沒附魔的、改過名字的、只有詛咒的和別種工具都不會動 |
| `betweenEqualOnesTheLowerLevelsAreMissedLess` | 三把劍其他都一樣時，放進去的是附魔等級最低的 |
| `oneWithANameLosesThemOnlyWhenThereIsNoOther` | 只有改過名字的劍有附魔時，才會放它進去 |
| `withoutEnchantmentsThereIsNothingToTakeOff` | 原因會說是沒有附魔，還是只有詛咒 |
| `theTwoMostWornPlainOnesAreJoined` | 兩把之中留下比較好的；附魔過的、改過名字的和別種工具都不會動 |
| `joiningNeedsTwoPlainOnes` | 附魔過的和改過名字的不算，提示會說可以改用鐵砧，附魔會留著 |
| `whatDoesNotWearOutIsNotJoined` | 兩疊泥土會拒絕 |
| `joiningHasToGiveMoreUsesThanTheBetterOneHas` | 多一次就可以；和之前一樣多，或什麼都做不出來時拒絕 |
| `anEnchantmentHasToBeGone` | 附魔都還在，或什麼都做不出來時拒絕 |
| `theReplyListsWhatIsTakenOffAndWhatStays` | 沒寫和有寫 `apply` 的回傳內容，用一把會留下詛咒的劍 |
| `theExperienceIsAtLeastHalfOfWhatTheyAreWorth` | 最少和最多的經驗，和原版一樣進位；兩個一樣時只寫一個數字 |
| `theReplyTellsWhatBecomesOfTwo` | 沒寫和有寫 `apply` 的回傳內容，用兩把劍 |

## MendingTest

玩家什麼時候把磨損的東西拿到非慣用手、讓經驗修它，以及拿哪一件。

| 測試 | 檢查什麼 |
|---|---|
| `nothingComesWithoutExperience` | 附近沒有經驗球，正在做的事也不會給經驗時，就沒有經驗要來 |
| `itWaitsAMomentForMore` | 最後一顆經驗球之後還會算 1 秒，不會更久 |
| `whatThePlayerDoesCanBringItUnseen` | 正在做會給經驗的事時，沒看到經驗球也算，做多久都算 |
| `whatDoesNotGetToThePlayerCountsNoMore` | 在附近停了 5 秒的經驗球不再算，但旁邊新來的會算 |
| `whatComesBackCountsAgain` | 中間離開過的會重新算 |
| `theOneThatHasLostTheLargestPartComesFirst` | 總次數少、大多用掉了的劍，排在用掉較多次但還剩很多的鎬子前面；兩件一樣時拿第一件 |
| `anotherSlotHasToBeFreeForTheWayBack` | 非慣用手空著時，換之前和換了之後都要有兩個空格 |

## SmithRulesTest

放進鍛造台的是什麼、什麼時候不行、什麼時候不拿做出來的東西，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatTheTableDoesNotTakeIsNamed` | 原因會寫出放不進去的物品、模板和材料，提示會說哪些東西要放在一起 |
| `whatIsNotInTheInventoryIsRefused` | 提示會說明穿著的東西要怎麼辦 |
| `whatIsNotCarriedCannotBeUsedUp` | 原因會寫出少了模板、材料還是兩個都少；有名字的不算 |
| `oneOfEachGoesInOutOfTheSmallestStacks` | 先放物品，再放材料和模板；改過名字的留著，也會說有幾個模板 |
| `whatIsInTheFirstSlotIsUsedUpToo` | 模板和材料放在第一格也算 |
| `theBestOneIsChanged` | 有好幾件時改附魔最多的，再來是磨損最少的；有別的紋飾沒關係 |
| `oneThatHasTheTrimAlreadyIsChangedLast` | 比較好但已經有這種紋飾的，排在普通的後面 |
| `whatChangesNothingIsRefused` | 什麼都做不出來，或和之前一樣時拒絕；已經有這種紋飾時原因會寫出來 |
| `theReplyTellsWhatBecomesOfTheTrim` | 沒寫和有寫 `apply` 的回傳內容，用有別種紋飾的盔甲，以及確認之後的原因 |
| `theReplyTellsWhatBecomesOfDiamondGear` | 沒寫和有寫 `apply` 的回傳內容，用一把變成獄髓的劍 |
