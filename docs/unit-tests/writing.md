# Signs and books (`core/writing`)

## ReadTargetTest

What the AI can ask to read.

| Test | What it checks |
|---|---|
| `aWholePositionIsAPlaceAndNoneIsABook` | With x, y and z it is a place, without any of them a book that is carried |
| `aPartOfAPositionIsRefused` | Without one of x, y and z |
| `aBookIsOnlyChosenAmongThoseCarried` | A position and a book together are refused |
| `pagesBeginWithOne` | The first page is 1, also when none is named; 0 is refused |

## ReadingTest

How texts on signs and in books are told.

| Test | What it checks |
|---|---|
| `aSignHasALineForEachSide` | Its id, position, whether it is waxed, and the lines of each side, joined without the empty ones |
| `aTextCannotPassForAnotherPartOfTheReply` | On a sign, on a page, in a title and as the name of an author, a text with quotes, line breaks and what looks like another side, an event and an error stays in its place |
| `norCanOneThatEndsWithABackslash` | On a sign, and on a page of which the rest is cut off, it becomes `/`, so that the quotes end there |
| `aBookHasALineForEachPage` | With title and author when it is signed, and from the page on that the AI wants |
| `aBookWithoutPagesIsNoError` | It has no lines; asking for its second page is refused |
| `aPageThatIsNotThereIsRefused` | The reason says how many pages there are |
| `aLongBookIsToldInParts` | 8000 characters in one reply are fine, also letters that take two in Java; `next_page` says where to go on |
| `aPageThatIsTooLongIsCutAndSaysSo` | One of 8001 characters has `cut=true` |
| `theOnlyBookIsReadWithoutSayingWhich` | It is read at once, and so is one that the AI names |
| `severalBooksAreListed` | One line for each, with its title or the 60 characters that it begins with |
| `aBookThatIsNotCarriedIsRefused` | Without any book, and with a number below or above those there are |

## WriteOrderTest

What the AI can ask to write.

| Test | What it checks |
|---|---|
| `theSideIsFrontOrBackOrLeftOut` | Any other side is refused |
| `aSignNeedsATextAndHasNoTitle` | Without a text, and with a title |
| `aBookNeedsATextOrATitleAndHasNoSide` | One of the two is enough |
| `aTitleThatNoPlayerCanTypeIsRefused` | 15 characters are fine, 16 are not |
| `whereItIsComesFirst` | A part of a position is refused before anything else |
| `lineBreaksAndTabsAreAsTheGameTakesThem` | Every kind of line break becomes the same one, and a tab becomes a space; in a title a line break does, too |
| `aCharacterThatTheGameDoesNotAllowIsRefused` | Such as the one that begins a color, in a text and in a title |

## LinesTest

How a text is put on the four lines of a sign.

| Test | What it checks |
|---|---|
| `eachLineOfTheTextIsOneOfTheSign` | Also an empty one; spaces at both ends go, and the rest stays empty |
| `aLineThatIsTooWideGoesOnAfterASpace` | One that just fits stays whole |
| `aWordThatIsTooWideIsBroken` | Never in the middle of a letter that takes two characters in Java |
| `aLetterThatIsWiderThanTheSignStillGetsALine` | So that it ends |
| `moreThanFourLinesAreRefused` | Those of the text and those that it is broken into; the reason says how many there are, and how much fits |
| `aLineThatTheServerDoesNotTakeIsRefused` | More than 384 characters, however narrow they are |

## SignRulesTest

Whether the player can write on a sign, and what the replies say.

| Test | What it checks |
|---|---|
| `theSideIsTheOneThatThePlayerStandsBefore` | When the AI names none; naming that one is fine, too |
| `theOtherSideIsOutOfReach` | The reason says in which direction to go |
| `aSignOnAWallHasOnlyAFront` | From behind it is out of reach, and its back is refused |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | Without `replace` it is refused |
| `aTextThatIsThereAlreadyIsNotWrittenAgain` | `already=true`, also on a waxed sign and on the other side |
| `nobodyWritesOnAWaxedSign` | Also not with `replace` |
| `whatOnlyCommandsMakeStays` | Also with `replace` |
| `theReplyTellsWhatTheServerHas` | `altered=true` when it is not what the AI wanted |

## PagesTest

How a text is put on the pages of a book.

| Test | What it checks |
|---|---|
| `aShortTextIsOnePage` | With an empty line in it |
| `theTextGoesOnWhereThePageIsFull` | A text that just fills a page stays on it |
| `emptyLinesAtTheTopAndAtTheBottomAreLeftOut` | Also where one page ends and the next begins |
| `threeDashesBeginAPage` | Only when nothing else is in the line; two such lines in a row make no empty page |
| `aTextWithoutAnythingIsRefused` | Only such lines and empty ones |
| `aBookHasAHundredPages` | One more is refused, and the reason says how many there are |
| `aPageThatTheServerDoesNotTakeIsRefused` | More than 1024 characters, however narrow they are |

## BookRulesTest

Which book is written in, and what the replies say.

| Test | What it checks |
|---|---|
| `aBlankBookIsTakenFirst` | Wherever it is, also one that only has empty pages, and also with `replace` |
| `aTextIsOnlyReplacedWhenTheAiSaysSo` | Without `replace` it is refused, also when the AI says which book |
| `theAiSaysWhichOfSeveralItMeans` | With two that have a text it has to; a number that there is not is refused |
| `nobodyWritesInASignedBook` | Also not with `replace`; without a `writable_book` the AI hears how to get one |
| `aBookIsSignedAsItIs` | The one with a text, not a blank one |
| `whatIsThereAlreadyIsNotWrittenAgain` | `already=true` for a book with this text and title; not when the AI names another book, or when only the title is new |
| `onlyTheBookThatWasChosenIsWrittenIn` | When another book, or none, is in its place by then, it is refused |
| `itIsWrittenOnceTheServerHasAnotherBookThere` | A signed book counts only when it is to be signed, and then also with the text that it had |
| `theReplyTellsWhatTheServerHas` | `altered=true` when it is not what the AI wanted |

## SignProgressTest

Writing on a sign, tick by tick.

| Test | What it checks |
|---|---|
| `theTextIsWrittenOnceTheScreenIsOpen` | Click, wait, write, wait for the server, done |
| `anotherTextBeforeItIsWrittenIsNotTheOwnOne` | A change before that does not count |
| `somethingStaysInTheWay` | It gives up after 3 seconds without a click |
| `theServerAnswersWithoutOpeningTheScreen` | It gives up a second after the answer |
| `theServerDoesNotAnswerTheClick` | It gives up after 5 seconds |
| `theServerDoesNotConfirmTheTextAndThatIsTheLongest` | It gives up 5 seconds after writing, and never takes longer than it says |
