# Replies (`core/result`)

## KvTest

How `key=value` pairs are written.

| Test | What it checks |
|---|---|
| `plainValuesAreWrittenAsIs` | Simple text and whole numbers are written as they are |
| `nullValuesAreSkipped` | A key without a value is left out |
| `wholeNumbersDropTheFractionAndOthersKeepOneDigit` | 20.0 becomes `20` and 19.34 becomes `19.3`; very large numbers keep `.0` |
| `aShareIsWrittenLikeOtherNumbers` | 12 of 40 is `12/40`, and 19.5 of 20 is `19.5/20` |
| `textWithSpacesStandsBetweenQuotes` | Quotes and line breaks in it cannot end it |

## SectionTest

| Test | What it checks |
|---|---|
| `eachThingGetsALineBelowTheHead` | A list is its first line and one line for each thing |

## ForeignTextTest

How text that somebody else wrote, such as the name of an item, gets into a reply.

| Test | What it checks |
|---|---|
| `spacesBecomeOneUnderscore` | Several spaces are one `_`, and those at the ends are left out |
| `lettersOfEveryScriptStay` | Chinese, accents and the marks of Hindi stay as they are |
| `nothingLooksLikeAnotherPartOfTheReply` | Line breaks, `=`, `\|`, `;` and `:` become `_` |
| `whatCannotBeSeenIsNotPassedOn` | So do characters without a width, those that turn the direction of writing around, and halves of characters |
| `neitherAreLettersAndAccentsThatShowNothing` | Blank letters, and accents in which a text can be hidden, become `_`; a name of only these is `_` |
| `nothingThatUnicodeSaysToIgnoreIsPassedOn` | The same for every character that Unicode calls ignorable |
| `aNameOfWhichNothingCanBeWrittenIsStillOne` | One of only signs or spaces is `_` |
| `aLongTextIsCut` | After 50 characters, and never within one |
| `aTextThatIsQuotedKeepsItsSigns` | Text that stands between quotes keeps its signs and spaces, except those at the ends |
| `aTextThatIsQuotedIsOneLineAndCannotEndTheQuotes` | Every kind of line break, tabs and several spaces become one space, and `"` becomes `'` |
| `norCanWhatLooksLikeQuotes` | Everything that Unicode calls easy to confuse with `"` becomes `'`, but for a letter of Yiddish; so do low and Chinese quotation marks |
| `norCanABackslashAtTheEndMakeThemAPartOfTheText` | Backslashes at the end, and those that Unicode calls the same, become one `/`; all others stay |
| `aTextThatIsQuotedHidesNothing` | What cannot be seen is left out, also every character that Unicode calls ignorable |

## ToolResultTest

The text of a success or an error.

| Test | What it checks |
|---|---|
| `okCarriesTheTextAndNoCode` | A success has its text and no error code |
| `aSuccessCanShowAPictureAndKeepsItWhenMoreIsSaid` | A success can have a picture, which stays when a line is added to the text |
| `errorUsesTheCodesDefaultHint` | An error ends with the usual hint of its code |
| `errorWithoutDefaultHintHasNoHint` | A code without a usual hint adds none |
| `explicitHintReplacesTheDefaultAndBlankRemovesIt` | A given hint is used instead; a blank one leaves the hint out |
| `errorIsAlwaysOneLine` | Line breaks in the reason or hint become spaces |
| `anErrorKeepsItsReasonToBeSaidInOtherWords` | The reason can be read by itself, in one line and without the hint; a success has none |
| `anErrorCanTellMore` | More can be said at the end of a reason, before the hint; a success stays as it is |
| `theNextStepOfAnErrorCanBeSaidInOtherWords` | The hint can be read by itself, also the usual one of the code; without one, and for a success, there is none |
| `errorNeedsAReason` | An error without a reason is refused |

## NextStepTest

What the hint says when it works from another place.

| Test | What it checks |
|---|---|
| `leadsToThatPlaceWithGoto` | It names the place and `goto`, and to call the tool again there |

## CountTest

Which numbers the AI may give for a `count` and the like.

| Test | What it checks |
|---|---|
| `anyNumberFromOneToTheMostIsFine` | 1 and the largest one are not refused |
| `nothingHasToBeSaid` | It may be left out |
| `anyOtherIsRefusedWithTheRange` | 0 and one more than the largest are refused, and the reason names the argument and the range |
| `withoutAMostOnlyLessThanOneIsRefused` | Where nothing limits it, any number from 1 on will do |
