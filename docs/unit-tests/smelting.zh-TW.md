# 熔煉（`core/smelting`）

## BurnTimesTest

用原版的時間名稱查燃料能燒多久。

| 測試 | 檢查什麼 |
|---|---|
| `aTimeIsFoundByItsName` | 煤炭能燒 8 個 |
| `aFasterFurnaceBurnsAFuelInHalfTheTimeRoundedDown` | 在高爐和煙燻爐裡是一半的時間，零頭捨去 |
| `aTimeOfADataPackIsNotKnown` | 其他名稱查不到時間 |

## FurnaceKindTest

熔爐、高爐和煙燻爐各自的差別。

| 測試 | 檢查什麼 |
|---|---|
| `aKindIsFoundByItsBlock` | 三種各有自己的方塊 id，其他方塊都不是熔爐 |
| `anItemTakesTenSecondsInAFurnaceAndFiveInTheOthers` | 每個物品要燒多久 |
| `whatAKindTakesIsNotRefused` | 這種熔爐能燒的物品不算錯誤 |
| `whatOnlyAnotherKindTakesIsRefusedWithThatKind` | 高爐不能燒食物；原因會寫出所有能燒的種類 |
| `whatNoKindTakesIsRefusedAsWell` | 完全不能燒的物品，不會寫出任何種類 |

## FurnaceTest

回傳內容怎麼描述一座熔爐，以及它還會燒多久。

| 測試 | 檢查什麼 |
|---|---|
| `theTimeLeftIsWithoutWhatIsSmeltedAlready` | 剩餘時間只算還沒燒完的部分 |
| `theTimeLeftIsOnlyForWhatThereIsFuelFor` | 燃料不夠時，剩餘時間只算有燃料的那幾個；完全沒有燃料時是 0 |
| `withTooLittleFuelItSaysForHowMany` | 燃料不夠時，寫出夠燒幾個 |
| `whatIsSmeltedAlreadyNeedsNoFuelAnyMore` | 燒到一半的物品只需要另一半的燃料；燃料的最後一個 tick 不算 |
| `fuelThatIsGoneWithoutAFireIsAboutToBurn` | 燃料少了、新的火卻還沒出現，就是正要點著，燒完會留下東西的（例如桶子）也一樣 |
| `aFurnaceThatBurnsOrHasAllItsFuelIsNotAboutTo` | 新的火已經出現，或燃料沒有變少，就不是 |
| `anEmptyFurnaceSmeltsNothing` | 沒有東西要燒時寫 `none`，就算火還沒熄 |
| `whatIsDoneAndStillInItIsTold` | 燒好還留在裡面的會寫出來，不管還有沒有東西要燒 |
| `aFasterFurnaceTakesHalfTheTime` | 在煙燻爐裡，要燒多久、燃料夠燒幾個和剩餘時間都用一半的時間算 |

## OrderTest

要放什麼進熔爐，或為什麼什麼都不放。

| 測試 | 檢查什麼 |
|---|---|
| `takesJustEnoughFuel` | 燒 8 個用一個煤炭，9 個用兩個 |
| `whatTheFurnaceHasIsCountedIn` | 燃料要夠燒原本的和新放的物品，再扣掉熔爐裡已有的燃料 |
| `aFurnaceThatBurnsForNothingBurnsOnUntilItIsFilled` | 沒有東西卻還在燒時，火要少算一秒 |
| `aLastItemThatIsNearlyDoneLeavesTheFurnaceBurningForNothing` | 最後一個快燒好時也一樣，但只補燃料時不用少算 |
| `anotherFuelIsTakenOutOnlyWhenMoreIsNeeded` | 熔爐裡的另一種燃料夠用就用它，不夠才拿出來，而且不再算進去 |
| `whatDoesNotBurnIsAlwaysTakenOut` | 燃料格裡的空鐵桶一定會拿出來，不管要做什麼 |
| `fuelAloneIsForWhatIsInTheFurnace` | 只寫燃料時，補到剛好夠燒裡面的物品；空的熔爐不放 |
| `takingOutNeedsNoFuel` | 只寫座標時，熔爐沒有燃料不算錯誤 |
| `withoutFuelNothingIsPutIn` | 沒有寫燃料時，錯誤會寫出現有的夠燒幾個，並列出玩家帶著的燃料 |
| `withTooLittleFuelTheChoicesAreNamed` | 燃料不夠時，寫出要幾個，以及每種燃料放一疊夠燒幾個 |
| `whatIsSmeltedCannotBurnAsWell` | 要拿去燒的原木不能又算成燃料 |
| `fuelThatDoesNotFitIsRefused` | 燃料超過一格的上限時拒絕 |
| `aFurnaceWithSomethingElseIsLeftAlone` | 不動熔爐裡別的東西；原因會寫是什麼，以及有沒有缺燃料 |
| `whatDoesNotFitIsNotPutIn` | 熔爐裡已有同樣的物品，剩下的空間放不下時拒絕；還放得下幾個時，提示會寫出數量 |
| `anEmptyFurnaceTakesNoMoreThanAStack` | 空的熔爐也不能一次放兩個不能堆疊的物品 |
| `whatThePlayerDoesNotCarryIsRefusedAtOnce` | 物品帶得不夠時，不打開熔爐就拒絕 |
| `whatDoesNotBurnIsNoFuel` | 指定的燃料不能燒時，不打開熔爐就拒絕 |
| `anErrorTellsWhatWasMoved` | 寫出拿出了什麼、放進了什麼，有動到的才寫 |
| `aFasterFurnaceTakesAsManyOfAFuelThatBurnsHalfAsLong` | 在高爐裡，一個煤炭也是燒 8 個，錯誤裡的數量也這樣算 |
| `theKindOfFurnaceIsNamed` | 用煙燻爐時，原因寫的是 `smoker` |

## FurnaceNewsTest

AI 什麼時候會知道熔爐燒完或停下。

| 測試 | 檢查什麼 |
|---|---|
| `whenEverythingIsSmeltedThatIsToldOnce` | 過了全部物品需要的時間就算完成；之後時間再過去，也只說一次 |
| `whatWasDoneAlreadyCountsAsWell` | 數量包括先前燒好的 |
| `aFurnaceThatGoesOutTooEarlyHasStopped` | 熄火超過一秒算停下；燒好和剩下的數量以熄火那時為準 |
| `aFurnaceCanBeOutForAMoment` | 剛開始或快結束時短暫沒有火，不算停下 |
| `whenTheFuelIsUsedUpItHasStopped` | 燃料只夠燒一部分時，燒完那些就算停下 |
| `aFurnaceThatIsGoneHasStopped` | 熔爐不見超過一秒算停下 |
| `aFurnaceThatIsGoneWhenItWouldBeDoneHasStoppedToo` | 等的這段時間剛好該燒完了也一樣，不會算完成 |
| `aFurnaceThatTheServerPutsBackIsNotGone` | 在那之前又回來的不算 |
| `farAwayItStandsStill` | 玩家離得很遠的時間不算 |
| `aFurnaceThatIsOutWhenThePlayerComesBackIsDone` | 可能有別的玩家在附近讓它繼續燒，所以算完成 |
| `aFurnaceThatIsGoneWhenThePlayerComesBackHasStopped` | 不見的不會算完成 |
| `usingTheFurnaceAgainReplacesWhatThereWasToTell` | 再次使用時，取消原本的事件或推算，重新計算 |
| `whatTheAiDidNotTakeOutStaysToBeTold` | 回傳錯誤之後，事件還是會說 |
| `aFurnaceThatWasBusyIsFollowedToo` | 回傳錯誤之後，還在燒的熔爐也會追蹤 |
| `eachFurnaceHasItsOwnNews` | 好幾座熔爐各有自己的事件 |
| `aFurnaceThatDoesNotBurnIsNoNews` | 沒有燃料或沒有東西要燒時，沒有事件 |
| `anotherWorldBeginsWithoutNews` | 離開世界後，事件和熔爐都不再記得 |
| `aFasterFurnaceIsDoneInHalfTheTime` | 高爐只要一半的時間就算完成 |
| `aFasterFurnaceThatGoesOutHasMadeTwiceAsMany` | 太早熄火時，燒好的數量用每個一半的時間算 |
