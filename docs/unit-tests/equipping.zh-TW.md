# 穿脫裝備（`core/equipping`）

## EquipRulesTest

穿上哪一件、把哪一件拿到非慣用手，以及哪些不能穿上或脫下。

| 測試 | 檢查什麼 |
|---|---|
| `whatIsAskedForIsPutOn` | 選中指定的物品，不是別的 |
| `itChangesPlacesWithWhatIsWorn` | 那個位置穿著別的東西時，還是可以穿上，就算原本的比較好 |
| `ofSeveralTheOneWithTheMostEnchantmentsIsPutOn` | 附魔種類多的優先，比剩餘次數重要 |
| `ofThoseTheOneThatLastsLongestIsPutOn` | 再選剩餘次數最多的，一樣多時選第一件；不會磨損的最耐用 |
| `whatIsToBeRepairedIsPutOnOnlyWhenThereIsNoOther` | 快壞的好裝備排最後，沒有別件時才穿 |
| `whatIsWornIsChangedOnlyForABetterOne` | 帶著的和身上穿的一樣好時不換 |
| `whatIsWornNeedNotBeCarried` | 已經穿在身上，又沒有帶著別件時，算成功 |
| `whatIsNotCarriedCannotBePutOn` | 拒絕，原因會列出帶著哪些能穿的，每種只寫一次 |
| `whatCannotBeTakenOffAgainIsNotPutOn` | 有綁定詛咒的會拒絕；有別件時穿別件 |
| `whatIsCursedStaysOn` | 身上穿的有綁定詛咒時，不能換也不能脫 |
| `aStackCannotChangePlacesWithWhatIsWorn` | 疊了好幾個時，那個位置沒穿東西才能穿上 |
| `itIsOnOnceWhatIsWornHasChanged` | 穿著的換成另一種物品就算穿上，就算比原本的差；同一種物品時，要比原本的好 |
| `whatIsWornCanBeTakenOff` | 身上穿的可以脫下 |
| `whatIsNotWornCannotBeTakenOff` | 拒絕，原因會列出身上穿了什麼 |
| `theReplyNamesWhatWasTakenOffForIt` | 回傳內容有穿上的東西、剩餘次數和換下來的東西；一疊時也寫有幾個 |
| `theReplyToTakingOffTellsHowManyThereAre` | 脫下時的回傳內容有剩餘次數，或有幾個 |
| `anythingGoesIntoTheOffHand` | 不能穿的東西也能拿到非慣用手，整疊也可以，那裡原本有別的東西也可以 |
| `ofSeveralStacksTheLargestGoesIntoTheOffHand` | 有好幾疊時拿最多的，一樣多時拿第一疊；但比較好的優先於比較多的 |
| `whatIsInTheOffHandIsChangedOnlyForABetterOne` | 那裡已經是同一種物品時，比較多或一樣好的都不換，也不需要另外帶著 |
| `whatIsNotCarriedDoesNotGetIntoTheOffHand` | 沒帶著時拒絕 |
| `whatIsInTheOffHandCanBeTakenBack` | 那裡的東西可以收回，有沒有指定非慣用手都一樣 |
| `whatIsNotInTheOffHandCannotBeTakenBack` | 不在那裡時拒絕，原因會寫出那裡是什麼，或是空的 |
