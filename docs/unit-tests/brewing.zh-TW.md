# 釀造（`core/brewing`）

## BrewsTest

釀造台會釀出什麼的表。遊戲測試會拿它和遊戲的配方核對。

| 測試 | 檢查什麼 |
|---|---|
| `anIngredientChangesThePotionAndNotTheBottle` | 地獄疙瘩和熔岩球對藥水、飛濺藥水和滯留藥水的作用都一樣，瓶子的種類不變 |
| `gunpowderAndDragonBreathChangeTheBottleAndNotThePotion` | 火藥把它變成同一種的飛濺藥水，龍之吐息變成滯留藥水 |
| `whatAnIngredientDoesNotChangeStaysAsItIs` | 其他瓶子維持原樣，加泥土時全部都是 |
| `eachBottleBecomesOnlyOneThingWithAnIngredient` | 同一種瓶子加同一種材料，在表裡只出現一次 |
| `aBottleIsMeantByItsNameOrWithoutThePotion` | 寫 `potion[water]` 或 `potion` 都算是指 `potion[water]`，寫別種藥水或別種瓶子不算 |

## StandTest

回傳內容怎麼寫釀造台的情況。

| 測試 | 檢查什麼 |
|---|---|
| `whatBrewsIsToldWithWhatItBecomes` | 寫出瓶子、材料、會變成什麼，以及燃料 |
| `bottlesThatTheIngredientDoesNotChangeStayAsTheyAre` | 放著不同的瓶子時，只有能改變的會變成別的 |
| `whenNothingBrewsItSaysSo` | 空的釀造台寫 `brewing=none` |
| `whatIsStillInItIsTold` | 沒有在釀造時，列出放在裡面的瓶子和材料 |
| `theBlazePowderThatLiesThereCountsAsFuel` | 放在裡面的烈焰粉，每個多算 20 次 |
| `whatWasJustPutInCountsAsBrewing` | 伺服器還沒說開始釀造之前，就當作已經在釀造 |
| `eachNameIsCounted` | 每個名稱只寫一次，附上有幾個 |

## OrderTest

要放什麼進釀造台，或為什麼什麼都不放。

| 測試 | 檢查什麼 |
|---|---|
| `takingOutIsAlwaysPossibleAndPutsNothingIn` | 沒有寫材料時不會拒絕，也不放東西進去，正在釀造時也一樣 |
| `whatIsNoIngredientIsRefused` | 材料寫泥土時，不打開釀造台就拒絕 |
| `anIngredientThatDoesNotChangeTheBottlesSaysWhichItDoes` | 錯誤會列出它能改變的瓶子；AI 要的那種瓶子裡有的話，就列那一種 |
| `whatMakesAnotherBottleSaysOfWhichKind` | 火藥和龍之吐息只寫任何釀好的藥水或飛濺藥水，不會全部列出來 |
| `upToThreeBottlesGoIn` | 有兩個就放兩個，有四個只放三個 |
| `blazePowderIsAddedOnlyWithoutFuel` | 沒有燃料時才放一個烈焰粉；沒有烈焰粉時，錯誤會寫出怎麼取得 |
| `theBlazePowderThatBurnsIsTold` | 寫出放進去當燃料的烈焰粉，錯誤裡也會寫，並和當材料的那個分開 |
| `theBlazePowderToBrewWithDoesNotBurn` | 沒有燃料時拿烈焰粉當材料，需要兩個 |
| `aBrewingStandThatBrewsIsNotDisturbed` | 正在釀造時不放東西進去；原因會寫出正在釀什麼 |
| `bottlesThatThePlayerDoesNotCarryAreNamedWithThoseTheyDo` | 錯誤會列出玩家實際帶著的藥水，沒有就不寫 |
| `whatIsStillInTheBrewingStandIsNotSaidToBeCarried` | 關於瓶子的錯誤會把玩家帶著的和還在釀造台裡的分開寫 |
| `whatComesOutCanGoInAgain` | 釀造台裡的瓶子和玩家帶著的一起算 |
| `withoutThePotionTheOneKindThatTheIngredientChangesIsMeant` | 寫 `potion` 時選材料唯一能改變的那一種，一種都沒有就拒絕 |
| `ofSeveralKindsTheAiMustNameOne` | 有兩種這樣的藥水時，錯誤會寫出是哪兩種 |
| `withoutTheIngredientNothingIsPutIn` | 只有瓶子沒有材料時拒絕 |
| `anErrorTellsWhatWasMoved` | 寫出拿出了什麼、放進了什麼，有動到的才寫 |

## BrewNewsTest

AI 什麼時候會知道釀造台釀好或停下。

| 測試 | 檢查什麼 |
|---|---|
| `whenThePlayerHearsItThatIsToldOnce` | 玩家聽到聲音就算釀好，晚一點也一樣，只說一次 |
| `aBrewingStandThatIsNotHeardInTimeHasStopped` | 時間到了之後 5 秒都沒聽到，就是有東西被拿走了 |
| `whereItIsNotHeardItIsReckoned` | 遠到聽不到時，過了需要的時間就算釀好 |
| `whenThePlayerMayHaveMissedItItIsReckonedToo` | 玩家曾經離那麼遠時也一樣 |
| `farAwayItStandsStill` | 遠到釀造台會停住的那段時間不算 |
| `aBrewingStandThatIsGoneHasStopped` | 不見超過一秒就算停下 |
| `oneThatTheServerPutsBackIsNotGone` | 一秒內又出現就不算 |
| `usingItAgainReplacesWhatThereWasToTell` | 再用一次時，事件或原本的推算會取消，重新開始；空的不再追蹤 |
| `whatTheAiWasNotToldStaysToBeTold` | 回傳錯誤之後，事件還是會說 |
| `aBrewingStandThatWasBusyIsFollowedToo` | 回傳錯誤時，正在釀造的也會追蹤 |
| `eachBrewingStandHasItsOwnNews` | 好幾座釀造台各有自己的事件 |
| `anotherWorldBeginsWithoutNews` | 離開世界時，事件和追蹤的釀造台都會取消 |
