# 告示牌和書（`core/writing`）

## ReadTargetTest

AI 能指定要讀什麼。

| 測試 | 檢查什麼 |
|---|---|
| `aWholePositionIsAPlaceAndNoneIsABook` | 有 x、y、z 時是某個地方，三個都沒有時是玩家帶著的書 |
| `aPartOfAPositionIsRefused` | x、y、z 少了其中一個 |
| `aBookIsOnlyChosenAmongThoseCarried` | 座標和書一起指定時會拒絕 |
| `pagesBeginWithOne` | 第一頁是 1，沒有指定時也是；0 會拒絕 |

## ReadingTest

怎麼把告示牌上和書裡的文字告訴 AI。

| 測試 | 檢查什麼 |
|---|---|
| `aSignHasALineForEachSide` | 它的 id、座標、有沒有上蠟，以及每一面的文字；各行接在一起，空的省略 |
| `aTextCannotPassForAnotherPartOfTheReply` | 告示牌、書頁、書名和作者名稱裡有引號、換行，以及看起來像另一面、事件或錯誤的文字時，都留在原本的位置 |
| `norCanOneThatEndsWithABackslash` | 告示牌上的，以及後面被截斷的書頁，最後的反斜線都換成 `/`，引號就在那裡結束 |
| `aBookHasALineForEachPage` | 已經簽名的有書名和作者；從 AI 想要的那一頁開始 |
| `aBookWithoutPagesIsNoError` | 一行都沒有；要讀第 2 頁時會拒絕 |
| `aPageThatIsNotThereIsRefused` | 原因會寫出總共有幾頁 |
| `aLongBookIsToldInParts` | 一次 8000 個字元可以，在 Java 裡占兩個位置的字也算一個；`next_page` 說明從哪裡接著讀 |
| `aPageThatIsTooLongIsCutAndSaysSo` | 一頁有 8001 個字元時會有 `cut=true` |
| `theOnlyBookIsReadWithoutSayingWhich` | 只有一本時直接讀，AI 指定的那一本也是 |
| `severalBooksAreListed` | 每本一行，寫出書名，沒有書名的就寫開頭的 60 個字元 |
| `aBookThatIsNotCarriedIsRefused` | 一本都沒有時，以及編號太小或太大時 |

## WriteOrderTest

AI 能要求寫什麼。

| 測試 | 檢查什麼 |
|---|---|
| `theSideIsFrontOrBackOrLeftOut` | 其他的面都會拒絕 |
| `aSignNeedsATextAndHasNoTitle` | 沒有文字，或寫了書名 |
| `aBookNeedsATextOrATitleAndHasNoSide` | 文字和書名有一個就夠 |
| `aTitleThatNoPlayerCanTypeIsRefused` | 15 個字元可以，16 個不行 |
| `whereItIsComesFirst` | 座標只寫一部分時，最先拒絕 |
| `lineBreaksAndTabsAreAsTheGameTakesThem` | 各種換行都變成同一種，定位字元變成空格；書名裡的換行也變成空格 |
| `aCharacterThatTheGameDoesNotAllowIsRefused` | 文字或書名裡有這種字元時，例如用來改變顏色的 |

## LinesTest

文字怎麼排進告示牌的四行。

| 測試 | 檢查什麼 |
|---|---|
| `eachLineOfTheTextIsOneOfTheSign` | 空的行也算；頭尾的空格去掉，剩下的行留空 |
| `aLineThatIsTooWideGoesOnAfterASpace` | 剛好放得下的一行不會斷開 |
| `aWordThatIsTooWideIsBroken` | 在 Java 裡占兩個位置的字不會從中間斷開 |
| `aLetterThatIsWiderThanTheSignStillGetsALine` | 這樣才排得完 |
| `moreThanFourLinesAreRefused` | 文字本身的行和斷開後多出來的行都算；原因會寫出有幾行、放得下多少 |
| `aLineThatTheServerDoesNotTakeIsRefused` | 超過 384 個字元，不管多窄 |

## SignRulesTest

玩家能不能在告示牌上寫字，以及回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `theSideIsTheOneThatThePlayerStandsBefore` | AI 沒有指定時；指定同一面也可以 |
| `theOtherSideIsOutOfReach` | 原因會寫出要往哪個方向走 |
| `aSignOnAWallHasOnlyAFront` | 從後面搆不到，寫背面會拒絕 |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | 沒有 `replace` 就拒絕 |
| `aTextThatIsThereAlreadyIsNotWrittenAgain` | 回傳 `already=true`，上了蠟的告示牌和另一面也是 |
| `nobodyWritesOnAWaxedSign` | 有 `replace` 也不行 |
| `whatOnlyCommandsMakeStays` | 有 `replace` 也一樣 |
| `theReplyTellsWhatTheServerHas` | 和 AI 想寫的不同時有 `altered=true` |

## PagesTest

文字怎麼排進書頁。

| 測試 | 檢查什麼 |
|---|---|
| `aShortTextIsOnePage` | 中間有一個空行 |
| `theTextGoesOnWhereThePageIsFull` | 剛好填滿一頁的文字不會多出一頁 |
| `emptyLinesAtTheTopAndAtTheBottomAreLeftOut` | 兩頁交接的地方也一樣 |
| `threeDashesBeginAPage` | 那一行沒有別的字時才算；連續兩行不會多出空白頁 |
| `aTextWithoutAnythingIsRefused` | 只有這種行和空行 |
| `aBookHasAHundredPages` | 多一頁就拒絕，原因會寫出需要幾頁 |
| `aPageThatTheServerDoesNotTakeIsRefused` | 超過 1024 個字元，不管多窄 |

## BookRulesTest

寫在哪一本書，以及回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `aBlankBookIsTakenFirst` | 不管放在哪裡；只有空白頁的也算空白，有 `replace` 時也一樣 |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | 沒有 `replace` 就拒絕，AI 說了是哪一本也一樣 |
| `theAiSaysWhichOfSeveralItMeans` | 有兩本都有字時一定要說；沒有那個編號時會拒絕 |
| `nobodyWritesInASignedBook` | 有 `replace` 也不行；沒有 `writable_book` 時會告訴 AI 怎麼做一本 |
| `aBookIsSignedAsItIs` | 簽有字的那一本，不簽空白的 |
| `whatIsThereAlreadyIsNotWrittenAgain` | 文字和書名都一樣的書回傳 `already=true`；AI 指定另一本，或只有書名不同時，照樣寫 |
| `onlyTheBookThatWasChosenIsWrittenIn` | 到時候那個位置是另一本書，或沒有書了，就拒絕 |
| `itIsWrittenOnceTheServerHasAnotherBookThere` | 要簽名時，簽了名的書才算，文字和原本一樣也算 |
| `theReplyTellsWhatTheServerHas` | 和 AI 想寫的不同時有 `altered=true` |

## SignProgressTest

在告示牌上寫字的每一刻。

| 測試 | 檢查什麼 |
|---|---|
| `theTextIsWrittenOnceTheScreenIsOpen` | 點下去、等待、寫字、等伺服器、完成 |
| `anotherTextBeforeItIsWrittenIsNotTheOwnOne` | 寫字之前的改變不算 |
| `somethingStaysInTheWay` | 3 秒內點不到就放棄 |
| `theServerAnswersWithoutOpeningTheScreen` | 伺服器回應後過 1 秒就放棄 |
| `theServerDoesNotAnswerTheClick` | 5 秒後放棄 |
| `theServerDoesNotConfirmTheTextAndThatIsTheLongest` | 寫完 5 秒後放棄，而且不會超過它說的時間 |
