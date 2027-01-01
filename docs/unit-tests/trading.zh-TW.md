# 交易（`core/trading`）

## OfferTest

商人的交易項目，以及可以交易幾次。

| 測試 | 檢查什麼 |
|---|---|
| `whatAPotionHoldsAndTheEnchantmentsAreInBrackets` | 藥水的名稱帶有效果，附魔書帶有附魔；其他的只有 id |
| `theIdOrOneOfTheEnchantmentsIsEnoughToNameIt` | 只寫 id、寫完整名稱，或寫好幾種附魔的其中一種，都是指這本書；寫別的附魔就不是 |
| `whatRunsOutFirstLimitsHowOftenItCanBePaid` | 要付兩種東西時，以先用完的為準 |
| `theSlotsLimitHowManyTradesAreDoneAtOnce` | 一次做的次數，不超過一格放得下的每種付出的東西，也不超過滑鼠拿得住的得到的東西 |
| `oneTradeIsAlwaysDone` | 交易一次得到的超過一疊時，還是會做一次 |
| `itIsAsGoodAsBeforeUnlessItCostsMoreOrIsAnotherOne` | 降價沒關係；漲價、要付別的東西或得到別的東西就不行 |

## TraderRulesTest

玩家和誰交易。

| 測試 | 檢查什麼 |
|---|---|
| `theNearestThatTradesIsTaken` | 選最近的，略過不交易的 |
| `oneThatThePlayerCannotClickOnIsPassedOver` | 在東西後面或搆不到的會略過，改選遠一點但點得到的 |
| `saysHowFarTheNextOneIs` | 最近的搆不到時的原因 |
| `allThatThePlayerCannotClickOnFromHereAreWorthTheWay` | 列出所有太遠或被擋住的，最近的在前；在原地就點得到其中一個時，一個都不列 |
| `saysWhatIsInFrontOfIt` | 前面有東西擋著時的原因 |
| `saysWhenThereIsNone` | 附近沒有人時的原因 |
| `theNearestWithTheProfessionThatIsAskedForIsTaken` | 指定職業或流浪商人時，選那種人之中最近的，不選別人 |
| `whoHasNoProfessionCanStillGetTheOneThatIsAskedFor` | 指定的職業現在沒有人能交易時，原因也會把沒有職業的村民算進去；指定流浪商人時不算 |
| `saysWhenThereIsNoneOfThatProfession` | 沒有人有指定的職業時的原因，提示寫的是 find_mobs 認得的名稱 |
| `saysHowToNameATrader` | 沒有這種職業時的原因 |
| `countsWhyNoneTrades` | 原因會寫出小孩、傻子、沒有職業的和正在睡覺的各有幾個 |
| `tellsWhatHelpsToKnowAboutEachReason` | 提示會說傻子永遠不交易。村民怎麼得到職業，寫在去找別的村民之前 |

## TradeRulesTest

選哪一個交易項目、什麼時候不交易，以及回傳內容怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `theListIsInTheOrderOfTheTrader` | 交易項目的清單，有價錢、還能交易幾次、付得起幾次和附魔 |
| `aWanderingTraderHasNoLevel` | 流浪商人的回傳內容沒有等級 |
| `theOfferIsFoundByWhatItGives` | 選給這種物品的項目 |
| `whatItDoesNotGiveIsRefused` | 原因會列出商人給的所有東西，每種只寫一次 |
| `severalWaysToGetItAreListedAndNoneIsTaken` | 要付的東西不同或附魔不同時，原因會列出這些項目，提示會說怎麼區分 |
| `whatIsPaidTellsThemApart` | 用 `pay` 選出其中一個，寫第二種要付的東西也可以 |
| `whatItDoesNotTakeIsRefused` | 原因會說可以改付什麼 |
| `thePlainOneIsMeantWhenThereIsAnEnchantedOneAsWell` | 普通的和附魔過的都有時，只寫 id 是指普通的 |
| `ofThoseThatDifferOnlyInTheNumbersTheCheapestIsTaken` | 選最便宜的；只有比較貴的還能交易這麼多次時，選比較貴的 |
| `whatIsSoldOutIsRefused` | 原因會說賣完了，或還能交易幾次；剛好交易這麼多次就沒問題 |
| `tooLittleToPayWithIsRefused` | 原因會說缺的東西有幾個；剛好夠就沒問題 |
| `everythingThatComesOutNeedsRoom` | 原因會說放得下幾次交易的；剛好放得下就沒問題 |
| `theReplyTellsWhatCameInAndWhatWasPaid` | 交易五次後的回傳內容，以及付兩種東西交易一次後的 |
| `whatWasPaidIsNotReckonedFromThePrice` | 中間降價時，回傳內容寫的是真正付掉的數量 |
| `whyOnlyAPartWasTradedIsTold` | 伺服器拒絕、空位沒了或項目變了的原因，在第一次交易之前和做了幾次之後都試 |
| `whatFallsOnTheGroundIsTold` | 沒有空位可放的原因，在第一次交易之前和做了幾次之後都試 |
| `anErrorInBetweenSaysWhatIsKnown` | 原因會說完成了幾次、哪些可能已經完成，以及怎麼看出沒有完成 |
