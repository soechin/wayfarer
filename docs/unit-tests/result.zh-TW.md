# 回傳內容（`core/result`）

## KvTest

`key=value` 的寫法。

| 測試 | 檢查什麼 |
|---|---|
| `plainValuesAreWrittenAsIs` | 簡單的文字和整數照原樣寫出 |
| `nullValuesAreSkipped` | 沒有值的鍵會省略 |
| `wholeNumbersDropTheFractionAndOthersKeepOneDigit` | 20.0 寫成 `20`，19.34 寫成 `19.3`；很大的數字保留 `.0` |
| `aShareIsWrittenLikeOtherNumbers` | 40 裡的 12 寫成 `12/40`，20 裡的 19.5 寫成 `19.5/20` |
| `textWithSpacesStandsBetweenQuotes` | 有空白的文字放在引號裡，裡面的引號和換行都不能讓它提早結束 |

## SectionTest

| 測試 | 檢查什麼 |
|---|---|
| `eachThingGetsALineBelowTheHead` | 一份清單是第一行，加上每樣東西各一行 |

## ForeignTextTest

別人寫的文字（例如物品的名稱）怎麼放進回傳內容。

| 測試 | 檢查什麼 |
|---|---|
| `spacesBecomeOneUnderscore` | 連續幾個空白換成一個 `_`，頭尾的空白去掉 |
| `lettersOfEveryScriptStay` | 中文、有重音的字母和印地文的符號照原樣寫出 |
| `nothingLooksLikeAnotherPartOfTheReply` | 換行、`=`、`\|`、`;` 和 `:` 都換成 `_` |
| `whatCannotBeSeenIsNotPassedOn` | 沒有寬度的字元、改變書寫方向的字元和半個字元也是 |
| `neitherAreLettersAndAccentsThatShowNothing` | 空白的字母，以及能藏文字的附加符號，都換成 `_`；整個名稱只有這些時就是 `_` |
| `nothingThatUnicodeSaysToIgnoreIsPassedOn` | Unicode 說可以忽略的每一個字元也一樣 |
| `aNameOfWhichNothingCanBeWrittenIsStillOne` | 只有符號或空白的名稱是 `_` |
| `aLongTextIsCut` | 只留 50 個字元，而且不會切在一個字元中間 |
| `aTextThatIsQuotedKeepsItsSigns` | 放在引號裡的文字保留符號和空白，只去掉頭尾的空白 |
| `aTextThatIsQuotedIsOneLineAndCannotEndTheQuotes` | 各種換行、定位字元和連續的空白都變成一個空白，`"` 換成 `'` |
| `norCanWhatLooksLikeQuotes` | Unicode 認為容易和 `"` 混淆的都換成 `'`，只有一個意第緒文字母例外；低位和中日文的引號也一樣 |
| `norCanABackslashAtTheEndMakeThemAPartOfTheText` | 最後面的反斜線，以及 Unicode 認為相同的符號，換成一個 `/`；其他位置的保留 |
| `aTextThatIsQuotedHidesNothing` | 看不見的字元都會去掉，包括 Unicode 說可以忽略的每一個字元 |

## ToolResultTest

成功和錯誤的文字。

| 測試 | 檢查什麼 |
|---|---|
| `okCarriesTheTextAndNoCode` | 成功時有文字，沒有錯誤碼 |
| `aSuccessCanShowAPictureAndKeepsItWhenMoreIsSaid` | 成功時可以帶一張照片，文字多加一行時照片還在 |
| `errorUsesTheCodesDefaultHint` | 錯誤最後附上該錯誤碼的預設提示 |
| `errorWithoutDefaultHintHasNoHint` | 錯誤碼沒有預設提示時就不附 |
| `explicitHintReplacesTheDefaultAndBlankRemovesIt` | 指定的提示會取代預設的；給空白就不附提示 |
| `errorIsAlwaysOneLine` | 原因和提示裡的換行會變成空白 |
| `anErrorKeepsItsReasonToBeSaidInOtherWords` | 可以單獨讀出原因，只有一行、不含提示；成功時沒有原因 |
| `anErrorCanTellMore` | 可以在原因的最後、提示之前多說一些；成功時維持原樣 |
| `theNextStepOfAnErrorCanBeSaidInOtherWords` | 可以單獨讀出提示，預設的提示也一樣；沒有提示或成功時就沒有 |
| `errorNeedsAReason` | 不接受沒有原因的錯誤 |

## NextStepTest

換個位置才做得了時，提示怎麼寫。

| 測試 | 檢查什麼 |
|---|---|
| `leadsToThatPlaceWithGoto` | 寫出用 `goto` 走到哪裡，到了再呼叫一次 |

## CountTest

AI 給 `count` 這類數字時，可以給多少。

| 測試 | 檢查什麼 |
|---|---|
| `anyNumberFromOneToTheMostIsFine` | 1 和上限都可以 |
| `nothingHasToBeSaid` | 可以不說 |
| `anyOtherIsRefusedWithTheRange` | 0 和超過上限的都拒絕，原因會寫是哪個參數、範圍多少 |
| `withoutAMostOnlyLessThanOneIsRefused` | 沒有上限時，1 以上都可以 |
