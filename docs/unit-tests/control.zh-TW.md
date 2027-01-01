# 控制與暫停（`core/control`）

## WaitLimitsTest

一次呼叫最多可以多久。

| 測試 | 檢查什麼 |
|---|---|
| `theAiWaitsLongerThanTheLongestCallTakes` | 啟動腳本讓 AI 等的時間，比一次呼叫最多的 140 秒，加上先落地的 3 秒和遊戲忙碌時的 10 秒還長 |
| `aCallStaysInFrontForAsLongAsTheAiWaits` | 啟動腳本讓 Claude Code 等到 AI 不再等的時間，才把呼叫移到背景 |

## ClickProgressTest

點一下讓方塊改變時（例如放置方塊），依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aBlockHasChangedOnceTheServerConfirmsIt` | 試到點得下去，再等伺服器；伺服器回應後才算完成 |
| `laterChangesDoNotDelayTheConfirmation` | 只等點下去的那一次變更，不等後來的 |
| `aBlockThatCannotBeClickedEndsIt` | 一直點不下去，太久就結束 |
| `aChangeTheServerTakesBackIsNone` | 伺服器回應時已經變回原樣，不算完成 |
| `aServerMayTakeTheChangeBackBeforeTheNextTick` | 伺服器在下一個 tick 之前就回應也一樣 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有回應就結束 |
| `anEarlyEndTellsOfAClickWithoutAnAnswer` | 中途被打斷時，回傳會寫出伺服器還沒回應的那次點擊 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的情況，剛好在宣稱的最多 tick 數結束 |

## InventoryProgressTest

在物品欄裡移動物品時（例如 `equip` 和 `drop`），依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `itIsDoneOnceTheServerHasMovedTheItems` | 馬上向伺服器提出要求，等它移動物品後才算完成 |
| `nothingIsMovedWhileTheScreenIsOpen` | 玩家開著畫面時會等 |
| `aScreenThatOpensAfterwardsDoesNotMatter` | 提出要求之後才打開的畫面不影響 |
| `aScreenThatStaysOpenEndsIt` | 畫面開著太久時結束 |
| `aServerThatDoesNotMoveThemEndsIt` | 伺服器沒有移動物品時結束 |
| `onceTheServerHasBeenAskedItMayBeDone` | 途中被停下時，只有在已經請伺服器移動之後，才會在原因裡說可能已經移好了 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |

## StationProgressTest

使用熔爐這類會打開畫面的方塊時，依上一個 tick 的結果決定這個 tick 做什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theItemsAreMovedOnceTheBlockIsOpen` | 點下去、等它打開、再等一個 tick，然後移動物品 |
| `theServerGetsATickMoreThanItTookToOpenTheBlock` | 會等伺服器這麼久，看它有沒有把東西放回去 |
| `theBlockWorksForAsLongAsItNeeds` | 方塊處理物品要多久就等多久，之後才開始等伺服器把東西放回去 |
| `aScreenThatIsClosedWhileTheBlockWorksEndsIt` | 方塊還在處理時畫面就關掉，就結束 |
| `whatTheServerPutsBackIsNotDone` | 東西被放回去時結束 |
| `aScreenThatIsClosedTooEarlyEndsIt` | 畫面太早關掉時結束 |
| `somethingInTheWayEndsIt` | 有東西擋著太久時結束 |
| `aServerThatDoesNotAnswerEndsIt` | 伺服器沒有打開它時結束 |
| `theLongestCourseEndsWithinTheMostTicks` | 最慢的過程剛好在它說的最多 tick 數結束 |

## AnswerTest

向伺服器要鐵砧這類有畫面的方塊裡的東西之後，等它回應。

| 測試 | 檢查什麼 |
|---|---|
| `theNumbersGetATickMoreThanTheItems` | 有回應的第一個跡象之後再等一個 tick，因為要花的等級比物品晚到 |
| `aServerThatDoesNotAnswerIsNotWaitedForAnyLonger` | 5 秒沒有回應時結束 |
| `anAnswerInTheLastTickStillCounts` | 還算數的最慢回應，剛好在它說的最多 tick 數結束 |

## LateScreenTest

點下方塊或生物的動作結束後，還要等它的畫面多久。

| 測試 | 檢查什麼 |
|---|---|
| `itIsClosedHoweverLateTheServerAnswers` | 伺服器還沒回應這次點擊時，打開的畫面會關掉 |
| `itIsClosedWhenItOpensALittleAfterTheAnswer` | 回應後的一秒內也一樣 |
| `aSecondAfterTheAnswerNoneIsExpected` | 過了這一秒就不再等 |
| `whatOpensAfterTheNextClickStaysOpen` | 回應之後玩家又點了一次時，下一個畫面屬於新的那一次，不會關掉 |
| `aNextClickBeforeTheAnswerChangesNothing` | 回應之前又點了一次時，和回應一起來的畫面還是會關掉 |
| `afterAClickThatIsNeverAnsweredItIsClosedForFiveSeconds` | 伺服器不會回應點在生物上的點擊；五秒內打開的畫面會關掉 |
| `fiveSecondsAfterAClickThatIsNeverAnsweredNoneIsExpected` | 過了這五秒就不再等 |
| `whatOpensAfterTheClickThatFollowsOneThatIsNeverAnsweredStaysOpen` | 玩家又點了一次生物時，下一個畫面屬於新的那一次，不會關掉 |

## AfloatTest

玩家在水裡什麼時候會自己按跳躍。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverSwimsPressesJump` | 在水面、水面下，以及頭在水裡站在水底時 |
| `whoeverHasTheHeadOutOnTheirFeetDoesNot` | 站在淺水裡、頭在外面時不按 |
| `onLandNobodyDoes` | 在陸地上不按 |
| `whoeverRidesOrFliesDoesNot` | 在船上、騎著動物或飛行時不按 |

## HoldingOnTest

玩家在梯子上什麼時候會自己按潛行。

| 測試 | 檢查什麼 |
|---|---|
| `whoeverHangsPressesSneak` | 掛在梯子、藤蔓之類的上面時 |
| `whereNothingIsClimbedNobodyDoes` | 在空中不按 |
| `whoeverStandsDoesNot` | 站在梯子底部不按 |
| `inScaffoldingItWouldTakeThemDown` | 在鷹架裡不按 |
| `whoeverSwimsRidesOrFliesDoesNot` | 在水裡、騎著東西或飛行時不按 |

## ControlTest

哪些工具能執行、最近執行的是哪個，以及 AI 是不是在玩。

| 測試 | 檢查什麼 |
|---|---|
| `everyToolRunsUntilPaused` | 玩家暫停之前，所有工具都能用 |
| `pausedAllowsOnlyStatus` | 暫停時只有 `get_status` 能用，其他回傳 `PAUSED` 錯誤 |
| `resumingAllowsEverythingAgain` | 恢復後所有工具又能用 |
| `theTurnOfTheAiComesWhenItIsNoLongerPaused` | 等戰鬥結束時，戰鬥因為暫停而結束，就繼續等到暫停結束 |
| `aPauseIsWaitedForNoLongerThanTheLongestTime` | 最多等到最長時間，就算還在暫停 |
| `theAiPlaysAfterACallUnlessItIsPaused` | 呼叫之後就算在玩，但玩家暫停它時不算 |
| `remembersTheLastToolThatRan` | 「最近的工具」是最後執行的那個，暫停時執行的也算 |
| `refusedCallsAreNotTheLastTool` | 被拒絕的呼叫不算 |

## FreeLookTest

執行動作時，玩家用滑鼠轉的鏡頭看向哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `withoutTheMouseTheCameraLooksWhereThePlayerDoes` | 鏡頭不會自己離開玩家的視線 |
| `duringAnActionItStaysAWhileAfterTheMouseHasMoved` | 馬上看向那裡並停留 3 秒，然後回到玩家的視線；玩家不會跟著轉 |
| `everyMovementCountsFromItsOwnTick` | 3 秒內滑鼠又動，就重新算 3 秒 |
| `whenTheActionEndsThePlayerTurnsToWhereTheCameraLooks` | 動作在 3 秒內結束時，玩家轉過去一次 |
| `anActionThatBeginsMeanwhileDoesNotTakeTheCameraAway` | 滑鼠動過之後 3 秒內開始的動作，不會把鏡頭帶走 |
| `oneThatBeginsLongAfterwardsDoes` | 更晚開始的動作就會 |

## HandoffTest

把工作交給 client thread 並等它做完。

| 測試 | 檢查什麼 |
|---|---|
| `answersWhatTheTaskReturns` | 呼叫的一方會拿到工作的結果 |
| `throwsWhatTheTaskThrows` | 呼叫的一方會收到工作本身的例外 |
| `aTaskThatDidNotStartInTimeNeverRuns` | 逾時之後，還在排隊的工作輪到時什麼都不做 |
| `aTaskThatStartedInTimeIsWaitedFor` | 已經開始的工作就算超過時限，還是會等到結果 |

## HudLineTest

HUD 的文字。

| 測試 | 檢查什麼 |
|---|---|
| `offWhenTheServerDidNotStart` | 伺服器沒啟動時顯示 AI 未連線，暫停中也一樣 |
| `nothingWhileTheAiDoesNotPlay` | 第一次呼叫之前，以及最後一次呼叫的 30 秒之後，都不顯示文字 |
| `anAiThatListensIsShownFromItsFirstCallOn` | AI 開著連線時，第一次呼叫之前一樣不顯示，但最後一次呼叫很久之後仍然顯示最近的工具 |
| `showsTheLastToolWhileTheAiThinks` | 沒有動作在執行時，顯示最近的工具做了什麼 |
| `showsWhatThePlayerDoes` | 有動作在執行時，顯示動作的內容，而不是工具 |
| `whatHasJustHappenedComesBeforeWhatThePlayerDoes` | 警告會取代動作和最近用的工具，但不會取代戰鬥；AI 沒在玩時不顯示 |
| `aWarningComesBeforeAFailure` | 失敗會取代動作，警告會取代失敗 |
| `theNextCallTakesThePlaceOfAFailureAtOnce` | AI 呼叫另一個工具時，顯示的是那個工具，不再是之前的失敗 |
| `aNoticeHasRoomOnlyWhenTheLineShowsIt` | 判斷能不能顯示警告的結果，和實際有沒有顯示一致：AI 正在玩時可以，戰鬥或暫停時不行 |
| `aWarningFromRightBeforeAFightIsSeenAfterIt` | 戰鬥和暫停的時間不算在它的 2 秒裡 |
| `aFailureFromRightBeforeAFightOrAPauseIsNotSeenAfterIt` | 戰鬥和暫停會讓失敗直接消失 |
| `pausedNamesTheKeyToResume` | 暫停時顯示恢復要按的鍵 |
| `aFightNamesTheMobsAndTheKeyToStop` | 玩家自己還手時，顯示是哪些生物和停止要按的鍵 |
| `pausedComesBeforeAFight` | 戰鬥還沒結束就暫停時，顯示 AI 已暫停 |
| `aMoveTakesThePlaceOfWhatThePlayerDoesForAMoment` | 一下子就做完的動作（例如閃開）會取代正在做的事、最近用的工具和戰鬥，1 秒後再換回來 |
| `ofAMoveAndAFailureTheLaterOneIsShown` | 失敗會取代這樣的動作，下一個動作又會取代失敗 |
| `aWarningComesBeforeAMove` | 有警告時先顯示警告，不顯示動作 |
| `whatThePlayerHasPickedUpIsBelowTheLine` | 玩家撿到的東西寫在第二行，戰鬥時也是 |
| `whatAPlayerHasPickedUpWhoPlaysAloneIsNotShown` | 第一次呼叫之前和暫停時沒有第二行，在那之前撿到的之後也不會顯示 |
| `whatComesInAFightStaysUntilAfterIt` | 玩家自己還手和替 AI 戰鬥的時間，都不算在它的 3 秒裡 |

## LastMoveTest

玩家最近做的、一下子就做完的動作。

| 測試 | 檢查什麼 |
|---|---|
| `itIsShownForASecondAfterIt` | 顯示 1 秒，之後消失 |
| `theNextOneTakesItsPlaceAtOnceAndForItsWholeTime` | 下一個立刻取代它，而且一樣顯示滿 1 秒 |
| `forgetsAtOnce` | 要它忘記之後就消失 |

## LootTest

玩家最近撿到的東西。

| 測試 | 檢查什麼 |
|---|---|
| `itIsShownForThreeSeconds` | 顯示 3 秒，之後消失；後來撿到的重新開始算 |
| `theSameItemIsCountedTogetherAndShownAnew` | 同一種物品加在原來的位置，每次撿到都重新算 3 秒 |
| `inAFightTheTimeDoesNotCount` | 戰鬥時不計時 |
| `ofManyKindsTheLastOnesAreNamed` | 3 種全部列出；4 種時列最後 3 種，並寫出總數 |
| `forgetsAtOnce` | 要它忘記之後什麼都不剩 |

## NoticeTest

HUD 短暫顯示的失敗或警告。

| 測試 | 檢查什麼 |
|---|---|
| `aFailureIsShownForASecond` | 失敗顯示 1 秒，之後消失 |
| `aWarningIsShownForTwoSeconds` | 警告顯示 2 秒，之後消失 |
| `onlyTheLastOneIsShownAndForItsWholeTime` | 新的失敗取代舊的失敗，新的警告取代舊的警告，而且都顯示滿自己的時間 |
| `whatComesNextEndsAFailureButNoWarning` | 有別的事發生時，失敗會消失，警告會留著 |
| `aFailureNamesTheToolAndTheKindOfError` | 工具要做的事，加上是哪一種錯誤 |
| `whatTheLineTellsByItselfIsLeftOut` | 暫停、被攻擊和碰到熔岩不算要顯示的失敗 |

## PlayingTest

AI 是不是正在玩，思考時也算。

| 測試 | 檢查什麼 |
|---|---|
| `theAiIsNotThereBeforeItsFirstCall` | 第一次呼叫之前不算在玩 |
| `aCallCountsBeforeTheNextTick` | 一呼叫就算在玩，不必等下一個 tick |
| `afterACallItMayThinkForAWhile` | 呼叫之後 30 秒內還算在玩 |
| `anAiThatListensMayThinkForAsLongAsItLikes` | 開著連線時，第一次呼叫之前和最後一次呼叫很久之後都算在玩，離開後就不算 |
| `oneThatListensIsEnough` | 兩條連線結束了一條，還是算在玩 |
| `theTimeBeginsWhenTheActionEnds` | 從呼叫的動作結束時開始算 |
| `aCallThatIsRefusedDoesNotCount` | 暫停時被拒絕的呼叫不算 |

## ReflexNewsTest

玩家自己做的事要告訴 AI 什麼；這裡以不是 AI 發動的戰鬥為例。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAnAttackNothingIsToldOrRefused` | 沒被攻擊時沒有消息，動作也能開始 |
| `duringAFightNoActionStarts` | 戰鬥中拒絕所有動作，原因會寫是哪些生物 |
| `aFightThatGoesOnIsToldEachTime` | 還沒打完時，每次都說 |
| `afterAFightNoActionStartsUntilTheAiHasBeenTold` | 打完後，說明結果之前都拒絕動作；結果只說一次 |
| `whatWasSentBeforeTheAiKnewStartsNoAction` | 和得知結果的呼叫一起送出的動作全部拒絕，AI 想過之後的第一個就可以 |
| `anAiThatIsAlwaysFastIsNotRefusedForever` | 得知結果 10 秒後，不管怎樣都可以開始動作 |
| `whatIsSentAtOnceIsRefusedByTheRealClockToo` | 用電腦真正的時鐘時，得知消息後馬上送到的呼叫一樣會拒絕 |
| `aSecondFightIsToldWithTheFirst` | 上一場的結果和正在打的這場一起說 |
| `theWayOutOfLavaIsToldInTheSameWay` | 離開熔岩和戰鬥一樣會說明、會拒絕動作，但錯誤不同 |
| `theWayOutOfDragonsBreathIsToldAsAnAttack` | 離開龍之吐息也一樣，錯誤和戰鬥相同 |
| `whatIsNotFoughtDoesNotKeepTheAiFromGoingOn` | 沒有還手的生物也會說，但不拒絕動作 |
| `withoutAFightNobodyWaits` | 沒有戰鬥時，不用等 |
| `whoeverWaitsGoesOnWhenTheFightIsOver` | 戰鬥中會等到打完，這時已經有結果可以說 |
| `lavaDuringAFightKeepsTheAiWaitingUntilThePlayerIsOut` | 戰鬥因為碰到熔岩而結束時，會等到玩家離開熔岩。戰鬥的結果馬上就能說，動作則因為熔岩而拒絕 |
| `whoeverWaitsGoesOnAfterTheLongestTime` | 還沒打完，也不會等超過上限 |
| `whoeverWaitsGoesOnWhenTheCallIsCancelledOrTheWorldIsLeft` | AI 取消呼叫，或玩家離開世界時，就不再等 |
| `anotherWorldBeginsAnew` | 離開世界後，之前的都不說，也不拒絕 |

## ThinkingTest

哪些呼叫是 AI 一起送出的，哪些是想過之後才送出的。

| 測試 | 檢查什麼 |
|---|---|
| `aCallLongAfterTheLastAnswerComesAfterAThought` | 上一個回覆的 0.8 秒之後才來的，是想過的 |
| `aCallRightAfterTheLastAnswerWasSentBeforeIt` | 更早來的是之前就送出的，不管上一個執行了多久 |
| `aCallWhileAnotherRunsWasSentTogetherWithIt` | 另一個還在執行時來的，是一起送出的 |

## StareTest

玩家要改看多低，才不會盯著平靜的終界使者的眼睛。

| 測試 | 檢查什麼 |
|---|---|
| `aLookThatMeetsNoEyesStaysAsItIs` | 沒有終界使者、平地上前方 5 格有一隻，或牠在旁邊、後面時，視線不變 |
| `aLookAheadGoesBelowTheEyesOfOneFarAway` | 平地上距離 20、30、64 格時，最多往下 3 度，而且照原版的規則已經夠了 |
| `aLookRightIntoTheEyesGoesAsFarAsItHasTo` | 距離 2、10、40 格時，最多比需要的多偏約 1 度 |
| `theLookGoesUpWhenThatIsNearer` | 下面還有另一隻時，以及原本看正下方時，會往上；原本看正上方時往下 |
| `whereAllLooksMeetSomeItStays` | 每個高度都有眼睛時，視線照原本要的 |
