# 聊天（`core/chatting`）

## ChatNewsTest

其他玩家說的話，AI 會聽到什麼。

| 測試 | 檢查什麼 |
|---|---|
| `whatOthersSayIsToldOnceInOrder` | 每則附上名字，照順序各說一次 |
| `whatIsForThePlayerAloneIsMarked` | 只說給玩家聽的有 `private=true` |
| `nothingInATextLooksLikeAnotherEvent` | 引號和換行不會讓文字提早結束 |
| `ofManyOnlyTheLastAreToldAndHowManyThereWereBefore` | 超過 20 則時只說最後 20 則，以及更早的還有幾則 |
| `anAiThatConnectsDoesNotHearWhatWasSaidBefore` | AI 連上之前說的不告訴它 |
| `inAnotherWorldNothingOfItIsTold` | 離開世界後都不再說 |

## SayingTest

AI 能說什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aTextIsOneLine` | 換行、定位字元和連續的空格都變成一個空格 |
| `theMarkStandsBeforeItOnce` | `[AI]` 在文字前面，AI 自己寫了也只出現一次 |
| `whatFitsCanBeSaid` | 251 個字元（加上開頭是 256 個），以及中間有 `/` 的中文 |
| `whatIsTooLongIsRefused` | 252 個字元就拒絕 |
| `aCommandIsRefused` | 開頭是 `/` 就拒絕，前面有空格也一樣 |
| `aCharacterThatTheGameDoesNotTakeIsRefused` | 拒絕 `§` |
| `nothingCanBeSaidOutsideAWorldOrWithTheChatTurnedOff` | 不在世界裡，以及聊天關掉時 |
| `twoMessagesAreASecondApart` | 一則訊息要等前一則多久 |
| `theReplyHasWhatWasSaid` | 伺服器顯示之後的回覆，以及沒有顯示時的 |
