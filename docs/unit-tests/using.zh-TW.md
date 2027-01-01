# 使用物品（`core/using`）

## UseRulesTest

`use` 能用哪些物品，其他的告訴 AI 什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatThePlayerCarriesCanBeUsed` | 能用而且玩家帶著的物品，不會拒絕 |
| `usesAnItemOnAPlaceSeveralTimes` | 用在位置上時，`count` 可以是 1 到 64 |
| `needNotBeToldHowOften` | 可以省略 |
| `refusesToUseItNeverOrTooOften` | 0 和 65 會拒絕 |
| `usesItOnlyOnceOnAnAnimal` | 沒有給位置時會拒絕 |
| `tellsHowOftenItWasUsedBeforeItEndedEarly` | 提早結束時，錯誤會說已經用了幾次；一次都沒用就不提 |
| `tellsOfAUseThatTheServerMayStillCarryOut` | 伺服器還沒確認的那一次，也會說明 |
| `anErrorThatComesAfterSomeUsesSaysSo` | 用過幾次之後才發生的錯誤，會說明用了幾次 |
| `whatIsNotCarriedCannotBeUsed` | 沒有帶著就拒絕，原因列出帶著哪些能用的，每種一次 |
| `saysWhenThereIsNothingToUse` | 沒有任何能用的時，會直接說明，提示要先去取得 |
| `anItemItDoesNotWorkWithIsRefused` | 不能用的物品會拒絕，原因列出哪些能用 |
| `namesTheToolForSuchAnItem` | 該用別的工具時，提示會寫出是哪一個 |
| `whatAnimalsTakeCanBeUsed` | 只能用在動物上的物品，也不會拒絕 |
| `listsWhatAnimalsTakeToo` | 原因也會列出玩家帶著哪些能用在動物上的 |
| `knowsWhatIsForPlaces` | 分得出哪些物品能用在位置上 |
| `knowsWhatIsThrown` | 分得出哪些物品可以丟出去 |
| `whenTheBlockStaysAsItWasTheNextStepDependsOnTheBlock` | 堆肥桶或草方塊沒有變時，提示會說下一步；樹苗沒有提示 |

## UseTargetTest

AI 是不是只給了一個目標，而且是這個物品能用的。

| 測試 | 檢查什麼 |
|---|---|
| `anItemForPlacesTakesAPosition` | 用在位置上的物品，可以給位置 |
| `anItemForAnimalsTakesAnAnimalOfThatKind` | 用在動物上的物品，可以給它能用的那種動物 |
| `theKindMayBeWrittenInFull` | 動物前面可以寫 `minecraft:` |
| `anItemForBothTakesEither` | 桶子兩種都可以給 |
| `anItemForPlacesTakesNoAnimal` | 用在位置上的物品，給動物會拒絕，提示會要求給位置 |
| `anItemForAnimalsTakesNoPosition` | 用在動物上的物品，給位置會拒絕，提示會列出能用在哪些動物上 |
| `anotherKindOfAnimalIsRefused` | 物品對那種動物沒有用時也會拒絕 |
| `namesTheToolThatDoesSomethingElseWithTheItem` | 物品還能用別的工具做別的事時，提示也會寫出是哪一個 |
| `withoutATargetTheHintNamesAllThatTheItemTakes` | 沒有給目標時，提示會列出這個物品能用在什麼上 |
| `whatIsThrownNeedsNoTarget` | 終界之眼可以不給目標 |
| `theHintSaysThatItCanBeThrown` | 給它動物而被拒絕時，提示會說它可以丟出去 |
| `anyPartOfATargetIsMoreThanNothing` | 只要給了一個座標或動物，就算有給目標，但不一定完整 |
| `onlyAWholePositionAloneIsAPlace` | 三個座標都給、又沒有給動物，才算是一個位置 |
| `twoTargetsAreRefused` | 位置和動物都給會拒絕，位置不完整時也一樣 |
| `aPartOfAPositionIsRefused` | 位置不完整會拒絕，原因會寫出少了什麼 |

## AnimalRulesTest

有好幾隻動物時，物品用在哪一隻上。

| 測試 | 檢查什麼 |
|---|---|
| `theNearestIsTaken` | 挑最近的 |
| `oneThatItDoesNothingToIsPassedOver` | 物品對牠沒有用的會跳過 |
| `oneThatThePlayerCannotClickOnIsPassedOver` | 玩家看不到或搆不到的也會跳過 |
| `aGrownOneComesBeforeAYoungOne` | 先挑成年的，就算幼年的比較近 |
| `aYoungOneIsTakenWhenThereIsNoOther` | 沒有成年的可以挑時，才挑幼年的 |
| `saysHowFarTheNextOneIs` | 搆不到時，原因會寫出物品對牠有用的最近一隻在哪裡、有多遠 |
| `allThatThePlayerCannotClickOnFromHereAreWorthTheWay` | 列出所有太遠或被擋住的，最近的在前：有成年的就不列幼年的；在原地就點得到其中一隻時，一隻都不列 |
| `saysWhatIsInFrontOfIt` | 夠近但被擋住時，原因會寫出前面是什麼 |
| `saysWhenThereIsNone` | 沒有這種動物時，會直接說明 |
| `countsWhyItDoesNothingToAny` | 對每一隻都沒有用時，原因會寫出各種理由有幾隻，提示會叫玩家去遠一點的地方找 |
| `tellsWhatHelpsToKnowAboutEachReason` | 提示也會附上每種理由有用的資訊，例如羊毛什麼時候長回來 |
| `tellsWhyAnAnimalIsNotTamed` | 已經馴服的，以及正在生氣的狼也一樣，後者會說什麼時候再呼叫一次 |
| `tellsWhyAPetIsNotHealed` | 沒受傷的寵物和別人的寵物也一樣 |
| `saysHowAShyOneComesToThePlayer` | 離會逃走的動物太遠時，原因會說怎樣牠才會自己過來 |
| `saysWhenNoShyOneComes` | 一隻都沒有過來時，原因會說玩家站了多久 |
| `tellsWhyAPiglinTakesNoGold` | 豬布林也一樣：豬布林蠻兵、正在追打別人的，以及手上已經有黃金的。什麼時候再呼叫一次，寫在去找別隻之前；只是有用的資訊寫在後面 |
| `namesAnotherOneWhenEnoughWereTried` | 試過的數量到上限時，提示會寫出一隻還沒試過的 |

## AnimalProgressTest

把物品用在動物上時，每個 tick 要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `itIsDoneOnceTheServerHasDoneIt` | 先點、再等，伺服器做了就完成 |
| `theServerCanAnswerBeforeTheNextTick` | 點完的下一個 tick 就可能完成 |
| `anotherAnimalIsTriedWhenNothingComesOfIt` | 沒有反應時換另一隻動物 |
| `onlySomeAnimalsAreTried` | 試過五隻就放棄 |
| `somethingThatStaysInTheWayEndsIt` | 太久都沒辦法點時會結束 |
| `itGoesOnWithAnotherUse` | 完成之後可以再點下一次，並計算次數 |
| `theWaitsBeforeAllUsesCountTogether` | 每次使用前等待的時間會加在一起算上限 |
| `theLongestCourseEndsWithinTheMostTicks` | 最長的過程剛好用完這個動作的 tick 上限 |

## PetOrderTest

玩家可以叫寵物做什麼，以及叫哪一隻。

| 測試 | 檢查什麼 |
|---|---|
| `takesWhatItCanTellToAPet` | `sit` 和 `stand` 都可以 |
| `refusesWhatNeverSits` | 不會坐下的種類會拒絕，提示會列出會坐下的 |
| `refusesAnythingElseToDo` | 其他命令會拒絕，提示會寫出這兩個 |
| `theNearestIsToldAlsoWhenItIsYoung` | 叫最近的一隻，不管是幼年還是成年，要走過去時也一樣 |
| `nothingIsToBeDoneWhenAllOfTheirOwnDoSo` | 玩家自己的都已經照做時算成功，回傳 `changed=false`，不管附近有沒有野生的或別人的 |
| `saysWhyNoneCanBeTold` | 一隻都不能叫時，原因會寫出各種理由有幾隻 |
| `oneThatCannotNowIsNotTakenForOneThatDoesSo` | 自己的寵物有一隻在水裡時，不會回傳 `changed=false`，提示會說什麼時候再呼叫一次 |
| `saysHowManyMoreThereAre` | 回傳內容會寫還有幾隻沒照做，沒有時不寫 |
| `saysWhatKeptItFromThat` | 寵物沒有照做、不見了，以及手上騰不出來時的錯誤 |
| `saysWhenTheServerMayStillDoIt` | 點完之後才結束的呼叫，錯誤會說已經點過 |

## OrderProgressTest

叫寵物坐下或站起來時，每個 tick 要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `isDoneWhenThePetDoesIt` | 先點、再等，寵物照做就完成 |
| `clicksOnceMoreWhenThePetHadThatOrderAlready` | 點了之後看不出變化時，再點一下 |
| `givesUpAfterTheSecondClick` | 第二下之後還是沒有就放棄 |
| `waitsLongerForOneThatIsToSitDown` | 等寵物坐下會等 6 秒，因為主人可能剛受傷 |
| `givesUpWhenNoClickIsPossible` | 3 秒都沒辦法點時會結束 |
| `endsWithinItsTime` | 最長的過程不會超過這個動作的時間 |

## BarterRulesTest

什麼時候不能和豬布林以物易物。

| 測試 | 檢查什麼 |
|---|---|
| `givesFromOneToAStack` | 1 到 64 個，或沒有寫，都可以；0 和 65 會拒絕 |
| `needsSomethingThatCalmsPiglins` | 沒有穿黃金裝備會拒絕，提示會寫出可以穿上的，或可以合成的 |
| `saysThatThereIsNoPiglin` | 附近沒有豬布林或豬布林蠻兵時，會直接說明 |
| `saysWhatKeepsThePlayerFromClicking` | 原因會寫出玩家在忙什麼，或有東西擋著 |
| `saysWhyAPiglinCanLeaveTheGold` | 豬布林沒有拿走金錠時，提示會說明只有伺服器才知道的原因 |
| `saysThatThePiglinKeepsLooking` | 牠一直不把金錠收起來時，原因會說明 |

## GiftProgressTest

從點擊到豬布林看完一個金錠，每一刻要做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `isAnsweredOnceThePiglinHasPutTheGoldAway` | 點擊、等待、拿走、在牠拿著時等待，不再拿著時就有結果 |
| `theServerCanAnswerTheClickBeforeTheNextTick` | 可以馬上就被拿走 |
| `thePiglinCanBeSeenWithTheGoldALittleLater` | 有半秒的時間，可以等到看見豬布林拿著金錠 |
| `doesNotClickAgainWhenThePiglinTakesNothing` | 5 秒內沒有拿走就結束，不會再點一次 |
| `norWhenTheKeyIsNoLongerSeenAsPressed` | 按鍵看起來不再按下時，也不會再點一次 |
| `somethingThatStaysInTheWayEndsIt` | 3 秒內都沒辦法點就結束 |
| `doesNotWaitForeverForAPiglinThatKeepsLooking` | 豬布林看的時間到原版的兩倍時就結束 |
| `saysWhatIsNotKnownYet` | 點擊前沒有；之後是有沒有拿走；再來是會換到什麼 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程，剛好在自己說的最長時間結束 |

## BarterProgressTest

一次 `barter` 什麼時候結束。

| 測試 | 檢查什麼 |
|---|---|
| `goesOnUntilThereAreEnough` | 一直到給完想要的數量 |
| `enoughIsNotStoppedByAnythingElse` | 給夠了就不寫 `stopped`，就算時間到了、金錠也沒了 |
| `givesNoMoreWhenTheTimeIsNearlyUp` | 再給一個可能來不及的那一刻起，就是 `stopped=time_up` |
| `withoutGoldItDoesNotBegin` | 沒有金錠是錯誤，會說怎麼取得 |
| `norGoOn` | 給了一個之後用完，是 `stopped=no_gold` |
| `theLastOneIsAnsweredInTime` | 最後一個金錠和換到的東西，都來得及在 140 秒內回傳 |
| `whenSomethingHasHappenedItGivesNoMore` | 該收尾時不再給金錠，回傳會說先決定什麼 |

## BartersTest

回傳內容和錯誤怎麼寫給了幾個金錠、換到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `listsWhatThePlayerGotAndWhereTheRestIs` | 玩家拿到的每種一行，掉在別處的一行並寫 `pos` |
| `whatThePlayerGotOnlyAPartOfIsOneAllTheSame` | 一疊只拿到一部分時，拿到的和剩下的各寫一行，但只算換到一樣東西 |
| `whatBecameOfItCanBeToldAnew` | 之前說過的會清掉，不會重複計算 |
| `saysHowManyBroughtNothing` | `for_nothing` 是什麼都沒換到的金錠有幾個 |
| `anErrorBeforeAnythingWasGivenStaysAsItIs` | 還沒給第一個時的錯誤，不會多寫什麼 |
| `anErrorSaysWhatWasGivenAndThrown` | 之後的錯誤會說給了幾個、換到什麼，還在飛的也算 |
| `anErrorSaysThatThePiglinStillLooksAtTheLastOne` | 最後一個還可能換到東西時，會說明 |
| `anErrorSaysThatThePiglinMayHaveTakenOne` | 伺服器還沒說最後一個有沒有被拿走時，會說明；第一個也一樣 |

## BucketRulesTest

桶子和瓶子能裝什麼，水和熔岩能倒在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `whatFlowsFillsNoBucket` | 流動的水或熔岩不能舀 |
| `anythingElseFillsNoBucketEither` | 不是水也不是熔岩的東西也不能 |
| `aBottleTakesOnlyWater` | 玻璃瓶不裝熔岩，也不裝流動的水 |
| `namesTheSourcesThatThePlayerSees` | 提示會列出看得到的源頭 |
| `waterIsNotPouredWhereItEvaporates` | 在地獄不倒水 |
| `lavaDoesNotEvaporate` | 熔岩不會因此被拒絕 |
| `waterMayBePoured` | 水可以倒在空的位置 |
| `nothingIsPouredIntoASourceOfTheSame` | 不倒進同一種源頭 |
| `waterIsNotPouredIntoASourceOfLava` | 不把水倒進熔岩源頭，提示會說怎麼讓它變成黑曜石 |
| `lavaIsPouredWhereItHardens` | 熔岩可以倒在會變成黑曜石的位置，那裡原本是水也可以 |
| `lavaIsNotPouredWhereItWouldFlow` | 其他位置都不行，提示會說哪裡可以 |

## FireRulesTest

打火石能用在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `fireMayBeLitWhereNothingBurns` | 附近沒有會燒的東西時可以點火 |
| `fireIsNotLitWhereItWouldSpread` | 會燒到附近方塊的位置不行，原因會寫出是哪個方塊，提示會說要離多遠 |
| `soulFireDoesNotSpread` | 靈魂火可以點在那裡 |
| `aPortalMayBeLitBesideWhatBurns` | 地獄傳送門也可以 |
| `whatBurnsByItselfMayBeLit` | 蠟燭可以點燃 |
| `whatBurnsAlreadyIsNotLit` | 已經燒著的不行 |
| `nothingIsLitInWater` | 泡在水裡的營火也不行，提示會說要放在沒有水的地方 |
| `nothingIsLitThatWouldHurtThePlayer` | 玩家站在裡面的也不行，提示會叫玩家走到旁邊 |

## CampfireRulesTest

什麼時候能用營火煮食物。

| 測試 | 檢查什麼 |
|---|---|
| `foodCooksOnACampfireThatBurns` | 營火燒著而且還有位置時可以 |
| `foodCooksOnNothingElse` | 其他方塊不行，提示會說要給營火的位置 |
| `nothingCooksWithoutAFire` | 沒有燒著的也不行，提示會說要先點燃 |
| `aFullOneTakesNoMore` | 放滿的也不行，提示會說多久以後有位置 |

## HoneyRulesTest

什麼時候能從蜂箱或蜂窩拿東西。

| 測試 | 檢查什麼 |
|---|---|
| `aFullHiveInSmokeGivesHoney` | 滿了而且有煙時可以 |
| `anotherBlockGivesNone` | 其他方塊不行，提示會說哪些可以 |
| `oneThatIsNotFullGivesNone` | 還沒滿的也不行，原因會寫出現在多滿 |
| `theBeesWouldAttackWithoutSmoke` | 沒有煙也不行，提示會說營火要放在哪裡 |

## TargetRulesTest

物品對哪些方塊有用。

| 測試 | 檢查什麼 |
|---|---|
| `saysWhatAToolIsForWhenItDoesNothing` | 鋤頭、蜂巢或剪刀對方塊沒有用時會拒絕，提示會說它能用在什麼上 |
| `anotherItemThatDoesNothingIsForAnotherBlock` | 表裡沒有的物品也一樣，提示會說用在別的方塊上 |
| `namesWhatLiesOnTheGround` | 只是被地面上的東西擋住時，原因會寫出是什麼，提示會說先破壞它 |
| `doesNotSendToBreakWhatThePlayerMayNot` | 玩家不能破壞它時，例如水，提示就不會這樣說 |
| `aToolThatDoesNothingFromBelowNeedsAnotherSide` | 除了底面幾乎看不到時，提示會說要走到看得到上面的地方 |
| `aComposterTakesPlants` | 堆肥桶收的物品可以用在上面 |
| `aComposterTakesNothingElse` | 別的物品不行，提示會說堆肥桶收什麼，以及滿了的可以用任何物品清空 |
| `boneMealMayBeUsedOnWhatGrows` | 骨粉能用在現在會長的植物上 |
| `boneMealIsNotUsedOnWhatNeverGrows` | 石頭不行，提示會說骨粉能用在什麼上 |
| `boneMealIsNotUsedOnWhatDoesNotGrowNow` | 現在不會長的植物不行，提示會說可能的原因 |
| `anEyeMayBePutIntoAnEmptyFrame` | 終界之眼能放進還沒有眼睛的終界傳送門框架 |
| `anEyeGoesOnlyIntoAFrame` | 別的方塊不行，提示會說框架在哪裡 |
| `aFrameTakesOneEye` | 已經有眼睛的框架不行 |

## EyeRulesTest

丟出終界之眼卻看不出方向的情況。

| 測試 | 檢查什麼 |
|---|---|
| `anEyeMayBeThrownInTheOverworld` | 在主世界可以丟 |
| `aDimensionOfADataPackCanHaveStrongholds` | 在原版沒有的維度可以試試看 |
| `noEyeIsThrownInTheNetherOrTheEnd` | 在地獄和終界會拒絕 |
| `saysThatNoneWasUsedUpWhenNoneFlew` | 眼睛沒有飛出去時，錯誤會說沒有用掉，以及可能的原因 |
| `saysWhenTheEyeWasNotInSightForLongEnough` | 眼睛太早不見或一直沒出現時，錯誤會說已經丟出一顆 |

## EyeFlightTest

從終界之眼的飛行看出要塞在哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `anEyeThatHasHardlyMovedTellsNothing` | 飛不到 1 格時還看不出什麼 |
| `afterABlockItTellsTheDirection` | 飛了 1 格就夠 |
| `anEyeThatDivesStraightDownIsClearToo` | 直直往下 1 格也夠 |
| `namesAPointFarAlongTheWay` | 回傳方位，以及那個方向 1000 格遠的一點，高度和玩家相同 |
| `theDirectionIsTheSameAfterTheFirstBlock` | 只飛 1 格和飛完全程，指出的是同一點 |
| `anEyeThatDivesIsNearTheStronghold` | 往下鑽代表很近，回傳要塞的起點 |
| `anEyeThatRisesFasterThanItFliesToTheSideIsNear` | 在 y=0 以下，往上飛得比往旁邊多，也代表很近 |
| `anEyeThatIsStillOnItsWayTellsTheSamePlace` | 還在飛的時候和飛到之後，說出的是同一個位置 |
| `anEyeRightAboveAStrongholdTellsThePlaceToo` | 完全沒有往旁邊飛時也一樣 |
| `anEyeThatRisesToTheCornerOfAChunkIsNear` | 從 y=0 以下飛向區塊的角落，就代表很近，不管停在多高 |
| `anEyeThatPassesACornerElsewhereIsNotNear` | 從 y=0 以上丟，或角落超過 12 格遠、在眼睛後方、不在路線上，都不算很近 |
| `withoutACornerOnItsWayAnEyeThatIsNotAtTheEndTellsOnlyThatItIsNear` | 往下鑽卻不是飛向角落時，還沒飛到之前只說 `near=true` 和方向 |
| `anEyeThatIsSeenLateIsNotNear` | 指路的眼睛就算前 3 格沒看到，也不會誤認成很近 |

## EyeWaysTest

兩顆終界之眼的路線在哪裡交叉。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstEyeTellsOnlyTheWay` | 一顆眼睛只說出方向和路上的一點 |
| `theSecondFromTheSideTellsWhereTheStrongholdBegins` | 從別的地方再丟一顆，就說出要塞的起點 |
| `itIsTheExactPlaceAlthoughTheEyesAreSeenALittleBesideTheirWay` | 兩顆看到的位置都偏了量到的最大誤差時，說出的位置還是準確的 |
| `anEyeFromNearlyTheSameWayTellsOnlyTheWay` | 從同一個地方、從路線前方，或只偏旁邊 30 格丟，都不會說出位置 |
| `anEyeThatWasNotFollowedFarIsLessExact` | 只看到它飛 1 格時，偏旁邊 80 格也不會說出位置 |
| `waysToTwoStrongholdsDoNotCrossAtTheCornerOfAChunk` | 交叉點不在區塊角落時不會說 |
| `waysThatCrossBehindTheEyesTellOnlyTheWay` | 交叉點在眼睛後方時也不會說 |
| `waysThatCrossBehindOnlyOneOfTheEyesTellOnlyTheWayToo` | 交叉點在一顆的前方、另一顆的後方時也不會說 |
| `anEyeIsComparedWithAllThatWereThrownBefore` | 會和之前每一顆比較，不只是上一顆 |
| `theMostExactCrossingCounts` | 有兩個交叉點時，說出比較準確的那個 |
| `theWaysAreForgottenWhenThePlayerLeavesTheWorld` | 忘掉之後，下一顆只說出方向 |
| `theyAreForgottenInAnotherDimension` | 換了維度也一樣 |
| `theyAreForgottenWhenAStrongholdIsFound` | 有一顆說很近之後，下一顆也一樣 |
| `whileThePlaceIsNotKnownTheNextEyeIsToBeThrownToTheSide` | 只知道方向時，下一步是到 `side` 再丟一顆 |
| `whereTheEyeSendsThePlayerTheNextOneTellsThePlaceUpToTheFarthestOfTheNearestStrongholds` | 要塞在 2848 格外時，在 `side` 丟的下一顆也會說出位置 |
| `whenThePlaceIsKnownTheNextStepIsToGoThereAndToSearch` | 知道位置後，下一步是走過去找傳送門；有 `near` 時直接找 |

## EyeProgressTest

終界之眼要看多久。

| 測試 | 檢查什麼 |
|---|---|
| `anEyeIsFollowedUntilThePlayerHasItAgain` | 飛行和掉落時都繼續看，直到玩家撿回來 |
| `anEyeThatWasThrownCanTakeSecondsToAppear` | 用掉了一顆卻還沒看到時，最多等 5 秒 |
| `theItemCanTakeSomeTicksToArrive` | 眼睛不見後，等掉落物半秒 |
| `anEyeThatNeverStopsFlyingIsNotFollowedForever` | 一直在飛的，最多看 9 秒 |
| `norIsOneThatFallsVeryDeep` | 一直往下掉的，最多看 3 秒 |
| `anEyeOnTheGroundIsWatchedALittleLonger` | 躺在地上後再看半秒，因為火或仙人掌還可能毀掉它 |
| `theLongestCourseEndsWithinTheMostTicks` | 最久的情況也不會超過動作宣告的 tick 數 |
