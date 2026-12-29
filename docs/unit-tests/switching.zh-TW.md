# 切換方塊（`core/switching`）

## SwitchRulesTest

點一下會讓門、控制桿、中繼器之類的方塊變成什麼狀態，什麼時候不點，以及怎麼回報。

| 測試 | 檢查什麼 |
|---|---|
| `eachKindHasItsOwnWords` | 門是 open 或 closed，控制桿和按鈕是 on 或 off，其他方塊也各有自己的說法 |
| `aClickGoesToTheNextState` | 每點一下，中繼器的延遲多一級，4 之後回到 1 |
| `aRepeaterTakesUpToThreeClicks` | 最多要點幾下，時間上限會用到 |
| `eachClickHasItsTimeAndWhatComesOffInTheEnd` | 切換一扇門和一個中繼器最多要多久 |
| `onlyWhatIsSetNeedsBuilding` | 冒險模式不能設定中繼器、比較器和日光感應器，但可以用門、控制桿和按鈕 |
| `allButAButtonStaysAsAClickLeavesIt` | 只有按鈕會自己彈回來，其他的都停在點出來的狀態 |
| `aRepeaterHasToBeTold` | 中繼器沒有寫延遲，或寫了不存在的延遲，會拒絕 |
| `aDoorHasToBeTold` | 門沒有寫狀態會拒絕，錯誤會說它現在是什麼狀態 |
| `aLeverAndAButtonNeedNotBeTold` | 控制桿和按鈕寫不寫狀態都可以 |
| `theStateHasToFitTheBlock` | 別種方塊的狀態會拒絕，提示會說有哪些 |
| `aButtonCannotBeSwitchedOff` | 按鈕不接受 `off`，因為它會自己彈起來 |
| `whatTheAiWantsIsTheTarget` | 有寫狀態時，就是要變成那個狀態 |
| `withoutAWishALeverChangesAndAButtonGoesOn` | 沒有寫時，控制桿會換成另一個狀態；按鈕則要變成 on，已經是 on 也一樣 |
| `saysWhatThePlayerDoes` | 錯誤和畫面上的狀態列怎麼稱呼這個動作 |
| `clicksWhenTheStateIsAnotherOne` | 門在另一個狀態時，沒有理由不點 |
| `doesNotClickWhenTheStateIsRight` | 狀態已經對了就不點，鐵門也一樣 |
| `anIronDoorDoesNotOpenByHand` | 鐵門會拒絕，提示會說怎麼打開 |
| `nothingOpensUnderAPlayerWhoWouldGetHurt` | 玩家會掉太深時，腳下的地板門不打開 |
| `nothingIsSwitchedThatLetsGravelFallWhereThePlayerIs` | 礫石會因此掉到玩家身上，或讓玩家腳下垮掉時，不打開也不關上 |
| `tellsTheStateThatTheServerHasConfirmed` | 點下去之後的回傳內容 |
| `anErrorAfterTheFirstClicksTellsWhatTheyHaveDone` | 中繼器要點的次數沒有點完時，錯誤會說它到了哪一級 |
| `onlyAClickThatHasWorkedTellsOfAChange` | 點過之後的回傳內容表示有改變；不用點的回傳內容和錯誤都不算 |
