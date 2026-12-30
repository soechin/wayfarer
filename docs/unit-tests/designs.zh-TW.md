# 檔案裡的設計（`core/designs`、`notes`）

## DesignFileTest

檔案的內容：分成哪幾段，以及寫了什麼說明。

| 測試 | 檢查什麼 |
|---|---|
| `aFileWithoutHeadingsIsOnePart` | 包含每一行 |
| `headingsDivideAFileIntoParts` | 分成三段，編號和行數都對；空白和換行寫法不同也一樣 |
| `theLinesInFrontSayWhatItIs` | 第一個標題前面以 `#` 開頭的行，是整個檔案的說明 |
| `theLinesOfAPartSayWhatThatIs` | 標題下面的說明和編號後面的字，是那一段的說明，不會當成方塊 |
| `withoutHeadingsAllSuchLinesAreAboutTheFile` | 寫在哪裡都一樣 |
| `whatOnlyLooksLikeAHeadingIsNone` | 沒有編號、寫成文字、`1st` 之類的，都只是說明 |
| `headingsAreNumberedOneAfterTheOther` | 少一個、重複，或不是從 1 開始；原因會寫出是哪一行 |
| `blocksInFrontOfTheFirstHeadingAreRefused` | 會寫出是哪一行 |
| `whatCannotBeReadIsToldWithItsLineInTheFile` | 從檔案開頭算起，說明也算一行；其他段還是讀得到 |
| `whatIsAboutSeveralLinesIsToldWithThoseOfThePart` | 沒有方塊的一段，以及門的上半和玻璃搶同一格 |
| `withoutAHintTheUserIsOnlyTold` | 下一步就只有告訴使用者 |

## DesignsTest

有哪些名稱，以及哪些參數不成立。

| 測試 | 檢查什麼 |
|---|---|
| `aFileCanBeBuiltWhereverItIs` | 單獨放或在資料夾裡都可以 |
| `anUnknownNameIsAnsweredWithThoseThatThereAre` | 少了副檔名或資料夾、大小寫不同，以及通往別處的路徑 |
| `ofVeryManyNamesOnlyTheFirstOnesAreTold` | 列 150 個，並說還有幾個 |
| `withoutAnyDesignTheUserIsToPutOneThere` | 提示會說檔名要怎麼結尾 |
| `aFolderIsNotBuiltAtOnce` | 提示會帶到其中一個檔案 |
| `allFoldersAndFilesCanBeLookedAt` | 看全部、看其中一個或看一段；沒有的會拒絕 |
| `onlyAFileHasParts` | 要看全部設計或資料夾的某一段會拒絕 |
| `ofSeveralPartsOneMustBeNamed` | 只有一段時可以不寫 |
| `aPartThatThereIsNotIsRefused` | 提示會寫出有哪些編號 |

## DesignReportTest

`read_design` 的回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `allDesignsAreListedFoldersFirst` | 資料夾寫有幾個檔案，檔案寫有多大 |
| `thoseThatTheAiHasSavedAreMarked` | 標上 `saved=true`，讀不懂的也一樣 |
| `withoutDesignsTheReplySaysWhereTheyGo` | 寫出資料夾、檔名要怎麼結尾，以及哪個工具可以存設計 |
| `theFilesOfAFolderAreToldTogether` | 全部的方塊數和範圍，並說要用同一個位置 |
| `aFileThatCannotBeReadDoesNotHideTheOthers` | 那一行會寫原因，大小不把它算進去 |
| `ofAFolderWithNothingToReadThereIsNoSize` | 只寫有幾個檔案 |
| `ofVeryManyFilesOnlyTheFirstOnesAreListed` | 列 150 個，並寫 `cut=true` |
| `thePartsOfAFileAreListedWithWhatTheyAreMadeOf` | 每一段的方塊數、範圍、種類和說明 |
| `ofManyKindsThoseWithTheMostBlocksAreNamed` | 列五種，不管怎麼擺都算同一種，並說還有幾種 |
| `aFileWithAPartThatCannotBeReadIsRefused` | 寫出是哪一行，以及使用者可以怎麼改 |
| `whatIsWrongInADesignOfItsOwnTheAiCorrects` | 提示請 AI 用 `write_design`，不是告訴使用者 |
| `aPartIsToldBlockByBlock` | 寫法跟 `build` 的一樣 |
| `aPartThatCannotBeReadIsRefused` | 只看一段時也一樣 |
| `ofAVeryLongPartOnlyTheFirstLinesAreTold` | 最多 30,000 個字元，只列完整的行，並寫 `cut=true` |
| `whatALongTextSaysOfADesignIsCut` | 超過 2,000 個字元就截斷，在清單裡是 100 個；不會把一個字切成兩半 |
| `whatCannotBeSeenSaysNothing` | 這時沒有 `about` |

## DesignReplyTest

`build` 的回傳內容，改成給只說了設計名稱的 AI 看。

| 測試 | 檢查什麼 |
|---|---|
| `theLastLineSaysWhichPartItWas` | 寫出檔案、第幾段、共幾段 |
| `aPartThatIsFinishedLeadsToTheNextOne` | 最後一段就沒有 |
| `whenTheTimeIsUpItIsToBeCalledAgain` | 用同樣的參數再呼叫 `build_design`，只剩墊腳方塊時也一樣 |
| `whatIsInTheWayIsTakenAwayOrStays` | 不會提到 `open`，因為那要寫在檔案裡 |
| `whatTheFileDoesNotNameGoesToBuild` | AI 要補的東西，另外用 `build` 放 |
| `noNextStepLeadsToBuildWithTheArgumentsOfTheOther` | 每一種放不了的原因，和每一種停下來的原因 |
| `anErrorKeepsItsCode` | 原因和提示寫的是 `build_design` |
| `whenAnotherBuildingIsRememberedTheStepsLeadToThisOne` | 怎麼改成記住這一棟 |
| `whatIsWrongWithTheBlocksIsForTheUser` | 沒有這種方塊時，寫出那一段是第幾行到第幾行 |
| `whatIsWrongInADesignOfItsOwnTheAiCorrects` | 同樣的錯誤，但檔案是 AI 自己寫的：用 `write_design` 改 |
| `whenThePlaceIsTooFarAwayThePlayerComesCloser` | `build` 的錯誤照原樣回傳，不會說是檔案的問題 |
| `aPlaceOutsideTheWorldIsAMatterOfTheNumbers` | 提示說的是 x、y、z，不是檔案 |

## OwnDesignTest

AI 想存的設計。

| 測試 | 檢查什麼 |
|---|---|
| `aNameHasSmallLettersDigitsAndTheEnding` | 最多 32 個字元 |
| `anyOtherNameIsRefused` | 大寫、空白、其他文字、少了副檔名、太長，以及通往別處的路徑 |
| `theReplySaysHowLargeItIs` | 幾段、幾塊、占的範圍，以及有沒有取代另一份 |
| `anotherOneWithThisNameStays` | 提示寫出兩種做法 |
| `aDesignIsWrittenOrDeletedAndNotBoth` | `remove` 和 `blocks` 或 `replace` 一起寫會拒絕 |
| `withoutBlocksNothingIsDeletedByMistake` | 提示寫出兩種做法 |
| `whatCannotBeReadAgainIsRefusedWithItsLine` | 沒寫位置的行、錯的標題，以及沒有方塊的一段 |

## DesignWriterTest

AI 的檔案，用真的資料夾檢查。

| 測試 | 檢查什麼 |
|---|---|
| `theFileHasWhatTheAiHasWritten` | 一字不差，而且 `read_design` 找得到 |
| `oneThatIsThereIsOnlyReplacedWhenTheAiSaysSo` | 沒有寫 `replace` 就維持原樣 |
| `theDesignsOfTheUserStayAsTheyAre` | 另一個資料夾裡有同名的設計 |
| `theAiDeletesItsOwnDesignsAndNoOthers` | 沒有存過的、使用者的，以及通往使用者檔案的路徑，都會拒絕 |
| `aLinkIsReplacedAndNotFollowed` | 連結指向的檔案不變 |
| `whatIsRefusedWritesNothing` | 連資料夾都不會建立 |
| `whenTheFileCannotBeWrittenTheErrorSaysSo` | 不會透露資料夾在這台電腦的哪裡 |
| `whenTheFileCannotBeDeletedTheErrorSaysSo` | 同上 |

## DesignFolderTest

使用者和 AI 的檔案，用真的資料夾檢查。

| 測試 | 檢查什麼 |
|---|---|
| `theFolderIsMadeSoThatTheUserFindsIt` | 只是讀取時不會建立資料夾；已經有的東西會留著 |
| `whenTheFolderCannotBeMadeTheGameGoesOn` | 已經有同名的檔案時，那個檔案不變 |
| `filesAndFoldersAreListedInTheOrderOfTheirNames` | 副檔名是大寫也可以 |
| `theDesignsOfTheAiAreListedWithThoseOfTheUser` | 照名稱排在一起，AI 的會標出來 |
| `ofTwoWithTheSameNameThatOfTheAiCounts` | 只列一次，使用者的是資料夾時也一樣；AI 的那份不在了，就再用使用者的 |
| `aDesignOfTheAiThatCannotBeReadIsNoMatterForTheUser` | 查看和蓋都一樣：提示請 AI 用 `write_design` |
| `besideTheDesignsOfTheAiNothingElseIsRead` | 沒寫完的檔案、資料夾和連結 |
| `whatIsNoDesignIsPassedOver` | 其他副檔名、隱藏檔、資料夾裡的資料夾，以及名稱像檔案的資料夾 |
| `nothingOutsideOfTheFolderCanBeRead` | 含有 `..` 的路徑、完整的路徑，以及現有名稱的其他寫法 |
| `linksAreNotFollowed` | 連到檔案或資料夾的都一樣，放在資料夾裡面的也是 |
| `aNameCanBeWrittenInAnyLanguageAndWithSpaces` | 照回傳寫的名稱就找得到，引號被換掉也一樣 |
| `aFileIsReadWithItsPartsOrOneOfThem` | 沒有的那一段會拒絕 |
| `aChangedFileIsReadAnew` | 下一次呼叫就是新的內容 |
| `aPartIsFoundToBeBuilt` | 也知道共有幾段；只有一段時不用寫 |
| `whatCannotBeBuiltIsNotFound` | 沒寫第幾段、沒有這一段、沒有這個名稱，以及檔案寫錯 |
| `aMistakeInOnePartDoesNotKeepTheOthersFromBeingBuilt` | 看整個檔案時會拒絕，並寫出是哪一行 |
| `aFileThatIsNoTextIsToldWithItsReason` | 其他檔案照樣列出 |
| `aFileThatIsTooLargeIsNotRead` | 1 MiB 可以，多一個位元組就不行 |
| `whenTheFolderCannotBeReadTheErrorSaysSo` | 不會透露資料夾在這台電腦的哪裡 |
