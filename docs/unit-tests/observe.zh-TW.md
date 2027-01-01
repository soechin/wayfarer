# 觀察（`core/observe`）

## CompassTest

方位的名稱。

| 測試 | 檢查什麼 |
|---|---|
| `namesTheEightPointsWithNorthAsMinusZ` | 八個方位，北是 -z、東是 +x |
| `picksTheNearestPoint` | 介於兩個方位之間時，選比較近的 |
| `noHorizontalLengthIsHere` | 正上方或正下方是 `here` |

## CoordsTest

座標的寫法。

| 測試 | 檢查什麼 |
|---|---|
| `roundsDownLikeBlockPositions` | 無條件捨去到方塊，負數也一樣 |

## SeenPlayerTest

其他玩家的清單怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whoIsInSightHasAPlaceAndTheirHealth` | 有位置、方向、距離和血量，躺在床上的人才有 `sleeping` |
| `fartherAwayOnlyAsMuchAsTheServerTells` | 只有位置沒有血量、只有區塊中央、只有方向，或 `where=unknown` |
| `theNearestComesFirstAndWhoseDistanceIsUnknownLast` | 各行的順序，其他都分不出先後時照名字排 |
| `whoIsInTheWayIsNamed` | 寫出另一個玩家的名字和位置，不然就寫 `something` 和 `such as a mob` |

## TameAnimalTest

清單怎麼寫馴服的動物。

| 測試 | 檢查什麼 |
|---|---|
| `whoseItIsAndWhetherItSits` | 寫 `yours` 或 `tame`，坐著時後面加 `sitting` |
| `onlyOnesOwnIsSaidToBeHurt` | 只有玩家自己的寵物少了血時才寫血量 |

## DayTimeTest

一天的時段。

| 測試 | 檢查什麼 |
|---|---|
| `eachPartFollowsTheOneBefore` | 每一段都從自己的第一個 tick 開始，前一個 tick 還算上一段 |
| `aNewDayGoesOnWithDay` | 換日、tick 重新算起時還是 `day` |
| `laterDaysAreLikeTheFirst` | 時鐘過了第一天會繼續往上加，結果一樣 |
| `countsTheDaysThatAreOver` | 一天的最後一個 tick 過了，才算過完一天 |
| `isWrittenInSmallLetters` | 回傳內容寫 `dusk`，不是 `DUSK` |

## KindIdsTest

AI 要找的方塊或生物種類，以及回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `idsAreSeparatedByCommas` | 空白、`minecraft:` 和最後多出的逗號都沒關係 |
| `anIdOfAnotherModKeepsItsNamespace` | `other:stone` 不是 `stone` |
| `whatIsNamedTwiceCountsOnce` | 同一個 id 有沒有 `minecraft:` 都算同一種 |
| `asManyAsAllowedAreFine` | 8 種不會被拒絕 |
| `moreAreRefused` | 9 種會被拒絕 |
| `whatIsMissingComesLast` | 回傳內容最後寫出一個都沒有的種類 |
| `whenAPartOfTheAreaIsUnknownTheNextStepIsToLookAgain` | 有 `partly_loaded` 時，提示說再找一次，還是一樣就往前走 |
| `nothingIsSaidOfWhatIsMissingWhenAllAreThere` | 每一種都有找到時，沒有那一行 |

## MobIdsTest

AI 可以找哪些生物。

| 測試 | 檢查什麼 |
|---|---|
| `mobsAreFine` | 史萊姆和牛不會被拒絕 |
| `noneIsRefused` | 一個 id 都沒有會被拒絕 |
| `tooManyAreRefused` | 9 種也會 |
| `whatIsNoMobIsNamed` | 只要有一個 id 不是生物就拒絕，原因會列出所有這樣的 id；提示會說怎麼找其他玩家 |

## BlockIdsTest

AI 可以找哪些方塊。

| 測試 | 檢查什麼 |
|---|---|
| `blocksAreFine` | 8 種方塊不會被拒絕 |
| `moreAreRefused` | 9 種會被拒絕 |
| `noneIsRefused` | 一個 id 都沒有也會被拒絕 |
| `whatIsNoBlockIsNamed` | 只要有一個 id 不是方塊就拒絕，原因會列出所有這樣的 id |
| `airIsRefused` | 有空氣就拒絕，不管還有什麼 |

## BoxTest

AI 要看的範圍。

| 測試 | 檢查什麼 |
|---|---|
| `theCornersComeInAnyOrder` | 每個方向上，哪一個角比較低都可以 |
| `bothCornersBelongToIt` | 從 -1 到 1 是三格 |
| `asManyBlocksAsAllowedAreFine` | 1000 格不會被拒絕，不管是立方體還是排成一列 |
| `moreAreRefusedWithTheLimit` | 1100 格會被拒絕，原因會寫出三邊的長度和上限 |
| `theLargestThatCanBeAskedForIsRefused` | 從最小到最大的數字圍成的範圍也會被拒絕，雖然格數多到算不出來 |
| `itsPlacesGoFromTheBottomUp` | 由下往上一層一層，同一層由北到南，同一排由西到東 |
| `theLastPlaceThatCanBeAskedForIsOnlyOne` | 座標是最大的數字時，逐格看也會結束 |
| `severalStandInOneText` | 好幾個範圍之間用 `;` 隔開 |
| `twoOverlapWhenTheyHaveAPlaceInCommon` | 共用一個角、或一個在另一個裡面，都算重疊；緊鄰的不算 |
| `theBoxAroundTwoHasBothInIt` | 最小的那個，一個在另一個裡面時也對 |
| `aBoxCanBeMoved` | 往東、往上和往南 |
| `noNumberOfAMovedBoxBecomesTooLargeToBeReadAgain` | 每個方向最大到 99,999,999，很大的數字也不會變成很小的 |

## BlockKindTest

方塊和它的狀態怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockWithoutPropertiesIsItsId` | 石頭就是 `stone` |
| `whatIsNotAsUsualIsTold` | 朝東、打開的門是 `oak_door[facing=east,open=true]` |
| `whatIsAsUsualIsLeftOut` | 與預設狀態相同的門是 `oak_door` |
| `theDistanceOfLeavesIsNotTold` | 離原木近的和遠的樹葉都一樣 |

## AreaListTest

哪一格是什麼方塊的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `ofAirOnlyTheNumberIsTold` | 全是空氣時沒有任何行 |
| `aSingleBlockHasNoNumber` | 只有一格時只寫座標 |
| `equalNeighborsAreJoinedInAllDirections` | 整塊石頭是一個範圍，座標是負數也一樣 |
| `whatDoesNotFitIntoOneBoxTakesMore` | 石頭中間夾著一格泥土時，石頭分成好幾塊 |
| `noPlaceIsToldTwice` | 兩條交叉的地方只屬於其中一條 |
| `aBoxGrowsUpOnlyAsAWhole` | 缺一格的那層不會跟下面那層合併 |
| `kindsComeInTheOrderFromTheBottomUp` | 最低的種類在前，在更高處又出現的還是同一行 |
| `whatIsUnknownIsNoAirAndComesLast` | 沒有載入或在世界之外的不算空氣，排在方塊後面 |
| `theLongestReplyWithTwoKindsIsWhatTheLimitSays` | 1000 格相鄰的都不同，又離世界中心很遠時，大約 18,000 個字元 |
| `placesInAnyOrderAreJoined` | 一格一格的位置不管順序，都會由下往上合併成範圍；沒有位置就沒有範圍 |
| `theLongestRowOfADesignIsOneBox` | 一排 32,768 格（一份設計最多能有的格數）能合併成一個範圍，不會讓堆疊溢位 |

## AreaReaderTest

讀同樣寫法的那幾行，AI 用它來指定哪裡放什麼。

| 測試 | 檢查什麼 |
|---|---|
| `anEntryIsABlockAndItsPlaces` | 一個 id，加上三個方向都有範圍的位置和一個單獨的位置 |
| `whatInspectAreaAnswersCanBeReadAsItIs` | 回傳內容的那幾行可以原樣讀回來，包括 `-`、`n=` 和狀態 |
| `anyWhiteSpaceIsBetweenTheWords` | 好幾項可以寫在同一行，一項也可以分成好幾行 |
| `whatDoesNoHarmIsPassedOver` | 橫線、`n=`、`minecraft:` 和多出的 `;` 都沒關係，`;` 單獨出現也一樣；其他模組的名稱會留著 |
| `bracketsHoldHowABlockStands` | 狀態的寫法和指令一樣，中間有空格或換行也可以 |
| `aRangeGoesInEitherDirection` | 由大到小和由小到大是一樣的範圍 |
| `openIsNoBlock` | `open` 和方塊分得開 |
| `thePlacesOfAnEntryComeOneByOne` | 一個範圍接一個範圍，每個都由下往上 |
| `aTextWithoutABlockIsRefused` | 沒有內容、只有空白、只有橫線、只有 `;` |
| `placesWithoutABlockAreRefused` | `at=` 寫在最前面，或同一個方塊後面有第二個 `at=` |
| `aBlockWithoutPlacesIsRefused` | 方塊在最後面、後面接著另一個方塊或不是 `at=` 的東西；原因會寫出是哪個方塊 |
| `positionsWithSpacesInBetweenAreRefused` | 單獨出現的位置會指出來，空格在 `;` 的哪一邊都一樣，提示會說要全部寫在一起 |
| `whatIsNoPositionIsRefused` | 數字太少或太多、小數、用橫線代替 `..`、`~`、大到世界放不下的數字，以及空的 `at=`；原因會寫出是哪個位置 |
| `whatIsNotWrittenLikeABlockIsRefused` | 大寫、不完整的括號、其他的鍵、逗號、引號和其他文字；原因會寫出是哪個詞 |
| `anIdHasNothingThatALineIsMadeOf` | id 只有小寫字母、數字、`_`、`.`、`:`、`/` 和 `-`；空格、換行、括號、引號和 `;` 都不行 |
| `airIsRefusedAndTheHintNamesOpen` | 提示會說怎麼把位置空出來，以及要拿掉東西時用哪些工具 |
| `asManyPlacesAsAllowedCanBeRead` | 全部加起來 32,768 格可以，`open` 的也算在內 |
| `moreAreRefusedBeforeTheyAreLookedAt` | 多一格就拒絕，多到算不出來的範圍也一樣 |
| `aLongTextIsReadInOneGo` | 20,000 個位置，以及長達五十萬個字母的詞 |
| `aRefusalSaysWhichLineItIsAbout` | 那個詞在哪一行，或沒寫位置的方塊在哪一行；說的是全部內容，或沒有錯時是 0 |

## SpawnLightTest

多亮的地方會生怪。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAnyLightItIsAlwaysDark` | 沒有日光，也沒有方塊的光時，隨時都會 |
| `theFaintestLightOfABlockKeepsMonstersAway` | 方塊的光有 1，就永遠不會 |
| `aLittleDaylightDoesNot` | 日光 7 是一直都暗，8 是只有晚上暗 |
| `theOpenIsDarkOnlyAtNight` | 日光全滿時，也是只有晚上暗 |
| `aTorchLightsTheOpenAtNight` | 露天的地方，方塊的光有 1 也就夠了 |
| `inTheNetherTheLightOfABlockHasToBeStronger` | 在地獄，方塊的光 7 還是暗，8 才夠亮 |
| `theSkyOfTheEndKeepsNoneAway` | 在終界，天空的光全滿也一直都暗，方塊的光有 1 就不暗 |
| `whereMonstersNeedItDarkerTheNightCanBeTooBright` | 如果某個維度的上限比晚上的光還低，露天的地方永遠不暗 |

## DarkPlacesTest

一個範圍裡暗處的回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `whereNothingIsDarkThereIsNone` | 什麼都沒有時是 `none=true` |
| `whatIsBrightEnoughIsNotTold` | 夠亮的地方不算 |
| `whatIsAlwaysDarkComesFirst` | 就算只有晚上暗的地方比較近，也一樣 |
| `whatIsNotKnownIsSaidWithAndWithoutAPlace` | 兩種情形都在第一行寫出 `partly_loaded=true` |
| `whatATorchAtOneWouldLightIsOnlyCounted` | 一排 31 格，寫出來的彼此隔 14 格，數量則是全部 |
| `lightGoesAsFarUpAsToTheSide` | 往東 4、往上 6、往南 4 格算夠遠，往上只有 5 格就不算 |
| `ofALongCaveOnlyTheNearestAreNamed` | 一排 101 格只寫出 6 格 |

## NearbyListTest

附近有什麼的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `nothingGivesNoLines` | 附近什麼都沒有時沒有任何行 |
| `oneLinePerKindWithTheNearestFirst` | 兩隻豬合成一行，附數量、較近那隻和另一隻的座標；只有一隻的牛不寫數量，也沒有 others |
| `aPileCountsAsManyAsItHolds` | 20 支和 3 支的兩堆火把合計 23；只有一堆的 7 個煤炭會寫數量，但沒有 others |
| `nearerKindsComeFirst` | 近的種類排在前面 |
| `heightCountsInTheDistance` | 上方 6 格的生物比旁邊 3 格的遠 |
| `sameDistanceGoesByName` | 距離相同時照名稱排 |
| `ofAKindOnlyTheNearestFewAreListed` | 7 格原木只有最近 6 格寫座標，近的在前，數量則全部算 |
| `aKindOfWhichThereIsNoneHasNoLine` | 找了但沒有的種類不會列出 |
| `theFirstOfTwoAtTheSameDistanceComesFirst` | 同一種距離相同的，維持原來的順序 |

## ConditionTest

玩家的哪些狀況只在有得說時才寫。

| 測試 | 檢查什麼 |
|---|---|
| `fullAirAndNoExperienceAreNotTold` | 空氣是滿的、沒有經驗值時都不提 |
| `airIsToldInSecondsThatAreCertain` | 比 15 秒少一個 tick 是 `14s`，不到一秒是 `0s` |
| `belowNothingThereIsNoAirLeft` | 原版會數到 -20，也寫成 `0s` |
| `experienceIsToldWithWhatTheNextLevelNeeds` | `level=12 xp=14/31` |
| `eitherALevelOrAPointIsExperience` | 只有等級沒有點數時會寫，還沒到第一級但有點數時也會 |

## EffectTest

玩家身上的效果怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsLeftIsToldInWholeSeconds` | 1800 tick 是 `90s`，不滿一秒的四捨五入 |
| `whatDoesNotEndLastsForever` | 不會結束的是 `forever` |
| `eachHasALineByItsId` | 不管原本的順序，都依 id 排 |
| `onlyAStrongerOneHasALevel` | 速度 II 有 `level=2`，速度 I 沒有 |

## EquipmentTest

玩家手上拿什麼、身上穿什麼的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `anEmptyPlaceIsToldAsWell` | 什麼都沒有時，六個部位還是各有一行，寫 `none` |
| `eachPlaceTellsWhatIsThereAndWhatItIsLike` | 非慣用手拿火把、每個部位都穿了東西：各在自己的部位，並寫出數量、剩餘次數、附魔和名稱 |
| `ofTheMainHandOnlyTheItemIsTold` | 慣用手拿著用過的鎬時，那裡只寫它的 id |

## ItemListTest

物品欄裡有什麼的那幾行。

| 測試 | 檢查什麼 |
|---|---|
| `stacksOfAKindShareALineInTheOrderOfTheFirst` | 兩疊同種物品加在一起算，只有一個時不寫數量 |
| `itemsThatWoreOutDifferentlyHaveTheirOwnLines` | 剩餘次數相同的鎬共用一行，不同的另外一行 |
| `detailsComeAfterWhatIsLeftOfIt` | 有附魔又有名稱的弓：附魔依 id 排，接著是名稱 |
| `itemsWithOtherDetailsHaveTheirOwnLines` | 同一種藥水共用一行，不同種或有名稱的另外一行 |
| `aNameIsOnlyAWord` | 名稱裡有換行和 `uses=9` 時，還是只在自己的值裡 |

## DurabilityTest

會磨損的東西什麼時候該留著修，以及磨損到哪個程度。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsPreciousOrEnchantedIsToBeRepairedBeforeItBreaks` | 珍貴或附魔的剩幾次就壞時要留著，多一次就不用 |
| `anythingElseIsUsedUntilItBreaks` | 普通的東西不管剩幾次都照用 |
| `aStepBeginsWithTheFirstUseThatIsNotMoreThanItsPercentage` | 20%、10% 和以下各級從第幾次開始，以共 1561 次和 59 次的東西為例 |

## WearNewsTest

AI 什麼時候會知道正在用的東西磨損了。

| 測試 | 檢查什麼 |
|---|---|
| `itIsToldAtTwentyPercentAtTenAndThenAtEachPercentLess` | 從第一次用到最後一次，只在這些時候通知 |
| `onlyWhatIsLeftNowIsTold` | 中間經過的次數不說，同樣的也不說兩次 |
| `afterARepairItIsToldAgain` | 次數變多不通知，之後再變少才說 |
| `aShieldIsInTheOffHand` | 盾牌寫 `slot=off_hand` |
| `eachItemHasItsOwnLine` | 手上的和穿著的各一行，並寫出所在的部位 |
| `whatIsPutAwayIsNotToldUntilItIsUsedAgain` | 收起來時不說，原樣拿回來時也不說 |
| `whatDoesNotWearOutIsNoNews` | 不會磨損的東西不說 |
| `anotherWorldBeginsAnew` | 離開世界後沒有東西要說，說過的可以再說 |

## RoomNewsTest

AI 什麼時候會知道物品欄沒有空格了。

| 測試 | 檢查什麼 |
|---|---|
| `theLastEmptySlotIsToldOnce` | 還有一格時不說，沒有了才說，而且只說一次 |
| `itIsToldAgainAfterThereHasBeenRoom` | 中間有過一個空格就會再說 |
| `whatHasPassedByThenIsNotTold` | 已經又有空格時不說 |
| `anInventoryThatWasFullFromTheStartIsNoNews` | 之前沒有過空格就沒有事件 |
| `anotherWorldBeginsAnew` | 離開世界後，在那裡有過的空格不算數 |

## WearWarningTest

什麼時候警告玩家有東西快壞了。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsAboutToBreakIsToldOnce` | 剩 10 次時說一次，之後更少也不再說，收起來再拿出來也一樣 |
| `afterARepairItIsToldAgain` | 曾經回到 10 次以上，之後會再說 |
| `eachItemIsToldByItself` | 說過一樣東西之後，另一樣還是會說 |
| `whatThePlayerWouldNotSeeIsToldLater` | HUD 沒有位置顯示時先不說，有位置了才說；這段期間修好過也算 |
| `anotherWorldBeginsAnew` | 離開世界後，說過的會再說 |
| `whatDoesNotWearOutIsNotTold` | 沒有使用次數的東西不說 |

## FreezeNewsTest

AI 什麼時候會知道世界被 `/tick freeze` 停住了。

| 測試 | 檢查什麼 |
|---|---|
| `theBeginningAndTheEndAreToldOnce` | 停住時說一行，寫出哪些東西不會動；又動時再說一行 |
| `whatHasPassedByThenIsNotTold` | 到下一次回答時已經又動了，就不說 |
| `anAiThatConnectsHearsOfItToo` | 新連線的 AI 不知道這件事，所以會說 |
| `anotherWorldBeginsAnew` | 離開的那個世界的事不再說 |

## SkyNewsTest

跟上次回傳時相比，時段和天氣有什麼改變。

| 測試 | 檢查什麼 |
|---|---|
| `theFirstAnswerHasNoNews` | 第一次沒有東西可以比，所以沒有事件 |
| `aChangeIsToldOnce` | 新的時段或天氣只說一次 |
| `timeAndWeatherHaveALineEach` | 兩個都變時，各有一行 |
| `onlyWhatItIsLikeNowIsTold` | 中間經過的不說，已經變回原樣的也不說 |
| `whatChangedInAnotherDimensionIsToldOnTheWayBack` | 沒有時段和天氣的維度裡沒有事件；回來後跟上次在那裡時比 |
| `anotherWorldBeginsWithoutNews` | 離開世界後重新開始比 |
