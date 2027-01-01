# 筆記（`core/notes`、`notes`）

## NotesTest

AI 能寫下什麼，以及怎麼再告訴它。

| 測試 | 檢查什麼 |
|---|---|
| `eachNoteHasALineInTheOrderOfTheNames` | 先寫有幾則，再每則一行；沒有筆記時只有第一行 |
| `theSameNameReplacesTheText` | 同一個名稱只會有一則 |
| `withoutATextTheNoteIsGone` | 其他筆記留著，之前讀到的也不會跟著變 |
| `aTextCannotPassForAnotherPartOfTheReply` | 內容有引號、換行，以及看起來像另一則筆記或事件的文字時，還是引號裡的一行 |
| `aNameHasOnlySmallLettersDigitsAndUnderscores` | 大寫、空白、點、斜線、換行和其他文字都會拒絕，所以名稱不可能是路徑 |
| `aLongNameIsRefused` | 32 個字元可以，33 個不行 |
| `aLongTextIsRefused` | 500 個字元可以，在 Java 裡占兩個位置的字也算一個；501 個不行。連續的空白只算一個 |
| `aTextThatShowsNothingIsRefused` | 只有看不見的字元時會拒絕 |
| `allNotesTogetherAreLimitedByTheLengthOfTheReply` | 回傳內容 8000 個字元可以，8001 個不行；這時仍能取代或刪除其中一則。原因會列出其他筆記裡最長的幾則和長度 |
| `whatIsNotThereCannotBeRemoved` | 刪除不存在的筆記會拒絕 |
| `thereAreNotesOnlyInAWorldThatCanBeToldFromOthers` | 不在世界裡，以及遊戲不知道是哪一台伺服器時，都沒有筆記，原因各不相同 |

## ServerKeyTest

怎麼認出伺服器上的世界。

| 測試 | 檢查什麼 |
|---|---|
| `theSameWorldHasTheSameKeyAfterARestart` | 區域網路世界、Realm 和伺服器的資料夾名稱，每個字都要一樣 |
| `anotherWorldHasAnotherKey` | 玩家、世界、連接埠或位址不同，名稱就不同；同樣的文字用在不同種類也不同 |
| `capitalLettersInAnAddressDoNotCount` | 位址換成大寫，名稱還是一樣 |
| `aKeyCanBeTheNameOfAFolderWhateverIsInTheName` | 只有小寫字母、數字和 `-`，最多 43 個字元；世界名稱裡有斜線、`..`、中文或長達 300 個字也一樣 |

## NotesNewsTest

AI 什麼時候會知道有筆記。

| 測試 | 檢查什麼 |
|---|---|
| `theNotesOfAWorldAreToldOnce` | 說出有幾則，而且只說一次 |
| `aWorldWithoutNotesIsNoNews` | 沒有筆記時不說 |
| `notesThatCannotBeReadAreTold` | 讀不了時會說讀不了，不說有幾則，也只說一次 |
| `whatTheAiHasReadIsNotTold` | 用過 `read_notes` 之後不說 |
| `anAiThatConnectsLaterIsToldToo` | 會再說一次，雖然之前的 AI 已經讀過 |
| `outsideAWorldNothingIsTold` | 進入第一個世界之前和離開之後都不說，還沒說過的也一樣 |
| `eachWorldIsToldByItself` | 離開世界再進入一個，會再說一次 |
| `theGameDoesNotWaitWhileTheNotesAreCounted` | 讀檔案時，遊戲的執行緒可以繼續 |

## NotebookTest

在真的資料夾裡讀寫筆記的檔案。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAFileThereAreNoNotesAndNothingIsWritten` | 讀取，以及刪除不存在的筆記，都不會產生檔案 |
| `whatIsWrittenIsThereAfterARestart` | 重新開啟後讀到的一樣，包括符號和中文；只有一個檔案，而且人也看得懂 |
| `theReplyHasWhatWasThereBefore` | 取代和刪除時會寫出原本的內容 |
| `theNotesAreCounted` | 沒有檔案時是 0 則；檔案損壞或讀不了時沒有數字 |
| `whatIsRefusedChangesNothing` | 名稱不對或內容太長時，檔案維持原樣，也不會多出別的檔案 |
| `asManyNotesAsAllowedCanBeReadAgain` | 檔案大到上限時，不會被當成損壞 |
| `aDamagedFileIsToldAndLeftAlone` | 只有一半的檔案、結尾後面還有東西的檔案、空的檔案、其他 JSON、同一個名稱出現兩次、有註解、太大、不是文字，以及不符合規則的名稱和內容，各有自己的原因。讀取和刪除都不會改到它 |
| `writingKeepsACopyOfADamagedFile` | 舊的檔案會用下一個可用的名稱複製一份，並寫在回傳內容裡；筆記本身被拒絕時則不會 |
| `whatACrashLeftUnfinishedIsNotRead` | 只寫了一半的新檔案沒有影響，下一則筆記會取代它 |
| `whenItCannotBeWrittenTheOldNotesStay` | 錯誤會說明，之前的筆記都還讀得到 |
| `whenItCannotBeReadNothingIsWritten` | 每次呼叫都回傳錯誤，而且不會透露資料夾在這台電腦的哪裡 |
| `aWorldThatIsGoneIsNotMadeAnew` | 世界已經刪除時，不會重新建立它的資料夾 |
| `eachWorldOnAServerHasAFileOfItsOwnInTheFolderOfTheGame` | 兩個世界不會共用筆記，也不會和同一個位置的存檔資料夾共用；讀取不會產生資料夾 |
| `theUserIsToldWhereADamagedFileOfAServerIs` | 提示會寫出從遊戲資料夾開始的路徑，複製的檔案就在原本的檔案旁邊 |
| `notesWrittenAtTheSameTimeAreAllKept` | 同時呼叫 20 次，20 則都會寫進去 |

## BuildingMemoryTest

在真的資料夾裡，一個世界還沒蓋完的建築和它的檔案。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAFileNothingIsRememberedAndNothingIsWritten` | 繼續、忘記、蓋完，都不會產生檔案 |
| `whatIsUnfinishedIsThereAfterARestart` | 重新開啟後讀到的一樣；只有一個檔案，而且人也看得懂 |
| `helperBlocksThatAreStillThereAreKeptWithIt` | 每一塊的位置和 id 都在，不缺方塊時也一樣；沒有的話檔案裡就不寫 |
| `whatIsFinishedIsNoLongerRemembered` | 檔案會刪掉 |
| `soIsOneThatIsFoundFinished` | 世界裡已經有它的每一塊時，不管是怎麼放上去的；還有缺的或沒人知道時不算 |
| `soIsOneWhoseDesignWasChangedBeforeItWasFinished` | 多了一扇窗和一個門口 |
| `finishingSomethingElseLeavesItRemembered` | 就算是蓋在它裡面的，例如家具，也一樣 |
| `aChangedDesignInTheSamePlaceReplacesIt` | 記住的是後來的設計 |
| `ofADesignThatLeavesSomeOfItOutTheReplySaysWhatIsForgotten` | 例如家具取代了外面的房子；同一份設計再來一次時就不用說 |
| `oneInAnotherPlaceIsNotRememberedInstead` | 留下之前的，回傳內容會說明 |
| `forgettingTellsWhatItWas` | 回傳內容有它的位置和設計，檔案會刪掉 |
| `aDamagedFileIsToldAndLeftAlone` | 只有一半的檔案、空的檔案、太大、少了名稱、不認得的名稱或同一個出現兩次、值的種類不對，以及不符合規則的維度、方塊和數量，各有自己的原因 |
| `theNextBuildingReplacesADamagedFileThatIsKept` | 舊的檔案會複製一份，回傳內容寫出名稱；沒有東西要記時則不會 |
| `forgettingKeepsACopyOfADamagedFile` | 留下複製的，原本的刪掉 |
| `whenItCannotBeWrittenTheReplySaysSo` | 回傳內容還是成功，但有 `remembered=false`；之前的還讀得到 |
| `whenItCannotBeReadTheAnswerSaysSo` | 繼續和忘記都回傳錯誤，而且不會透露資料夾在這台電腦的哪裡 |
| `onAnUnknownServerNothingIsRemembered` | 回傳內容會說原因 |
| `whetherOneWillBeRememberedIsKnownBefore` | 記著另一個建築時，或在不明的伺服器上，就不會記住 |
| `eachWorldOnAServerHasABuildingOfItsOwn` | 檔案就在那個世界的筆記旁邊 |
| `ofSeveralAtTheSameTimeOneIsRemembered` | 同時呼叫 20 次、位置都不同時，只記住一個，其他的會說沒有記住 |

## PlaceMemoryTest

一個世界裡[用過的地點](places.zh-TW.md)和它的檔案，用真的資料夾測試。

| 測試 | 檢查什麼 |
|---|---|
| `withoutAFileThereAreNoPlacesAndNothingIsWritten` | 查詢，以及忘掉不存在的地點，都不會產生檔案 |
| `whatIsUsedIsThereAfterARestart` | 重新讀取的內容相同，而且只有一個檔案 |
| `aPersonCanReadTheFile` | 每個地點只寫它有的項目 |
| `whoeverOrdersAChangeDoesNotWaitForIt` | 硬碟慢的時候遊戲照常進行，這段時間交代的事也會做完 |
| `manyChangesAreAllMadeOneAfterTheOther` | 一次交代 100 個地點，全部都在 |
| `whatComesAfterAChangeThatFailsIsDoneAllTheSame` | 一個失敗不會擋住下一個 |
| `aDamagedFileIsToldAndLeftAlone` | 只有一半的檔案、空的、太大的、缺少或不認得的名稱、種類不對的值，以及不合規則的 id、座標或數字：各有各的原因 |
| `theNextPlaceReplacesADamagedFileThatIsKept` | 舊的檔案會複製一份；沒有東西要記時則不會 |
| `whenItCannotBeReadTheAnswerSaysSo` | 錯誤不會透露資料夾在這台電腦的哪裡 |
| `whenTheWorldIsDeletedNothingIsWritten` | 已刪除的世界，不會重新建立它的資料夾 |
| `asManyPlacesAsAllowedCanBeReadAgain` | 檔案大到上限時，不會當成損壞 |
