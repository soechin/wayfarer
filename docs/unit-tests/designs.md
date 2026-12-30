# Designs in files (`core/designs`, `notes`)

## DesignFileTest

What is in a file: its parts, and what it says of itself.

| Test | What it checks |
|---|---|
| `aFileWithoutHeadingsIsOnePart` | All of its lines |
| `headingsDivideAFileIntoParts` | Three parts with their numbers and lines, with other spaces and line ends as well |
| `theLinesInFrontSayWhatItIs` | The lines with `#` before the first heading are about the file |
| `theLinesOfAPartSayWhatThatIs` | Those below a heading and the words behind its number are about the part, and are no blocks |
| `withoutHeadingsAllSuchLinesAreAboutTheFile` | Wherever they stand |
| `whatOnlyLooksLikeAHeadingIsNone` | No number, a word, `1st` and the like only say something about the design |
| `headingsAreNumberedOneAfterTheOther` | One that is missing, there twice, or does not begin with 1: the reason has the line |
| `blocksInFrontOfTheFirstHeadingAreRefused` | With the line |
| `whatCannotBeReadIsToldWithItsLineInTheFile` | Counted from the beginning of the file, with the lines about the design; the other parts can be read |
| `whatIsAboutSeveralLinesIsToldWithThoseOfThePart` | A part without blocks, and a door whose upper half is in the way of glass |
| `withoutAHintTheUserIsOnlyTold` | The next step ends there |

## DesignsTest

Which names there are, and what the AI cannot mean.

| Test | What it checks |
|---|---|
| `aFileCanBeBuiltWhereverItIs` | By itself or in a folder |
| `anUnknownNameIsAnsweredWithThoseThatThereAre` | Without the ending or the folder, with capitals, and paths that lead elsewhere |
| `ofVeryManyNamesOnlyTheFirstOnesAreTold` | 150, and how many more there are |
| `withoutAnyDesignTheUserIsToPutOneThere` | The hint says what the name must end in |
| `aFolderIsNotBuiltAtOnce` | The hint leads to one of its files |
| `allFoldersAndFilesCanBeLookedAt` | All of them, one of them, or a part; an unknown one is refused |
| `onlyAFileHasParts` | A part of all designs or of a folder is refused |
| `ofSeveralPartsOneMustBeNamed` | It may be left out for a single one |
| `aPartThatThereIsNotIsRefused` | The hint has the numbers that there are |

## DesignReportTest

The replies of `read_design`.

| Test | What it checks |
|---|---|
| `allDesignsAreListedFoldersFirst` | A folder with how many files it has, a file with its size |
| `thoseThatTheAiHasSavedAreMarked` | With `saved=true`, also one that cannot be read |
| `withoutDesignsTheReplySaysWhereTheyGo` | The folder, what the names must end in, and the tool that saves one |
| `theFilesOfAFolderAreToldTogether` | The blocks of all of them and the box around them, and that they take the same place |
| `aFileThatCannotBeReadDoesNotHideTheOthers` | Its line has the reason; it does not count for the size |
| `ofAFolderWithNothingToReadThereIsNoSize` | Only how many files there are |
| `ofVeryManyFilesOnlyTheFirstOnesAreListed` | 150, with `cut=true` |
| `thePartsOfAFileAreListedWithWhatTheyAreMadeOf` | Each with its blocks, its box, its kinds and what is written about it |
| `ofManyKindsThoseWithTheMostBlocksAreNamed` | Five, however they stand, and how many more there are |
| `aFileWithAPartThatCannotBeReadIsRefused` | With the line and what the user can do |
| `whatIsWrongInADesignOfItsOwnTheAiCorrects` | The hint leads to `write_design`, and not to the user |
| `aPartIsToldBlockByBlock` | In the form that `build` takes |
| `aPartThatCannotBeReadIsRefused` | The same for a single part |
| `ofAVeryLongPartOnlyTheFirstLinesAreTold` | Whole lines up to 30,000 characters, with `cut=true` |
| `whatALongTextSaysOfADesignIsCut` | After 2,000 characters, in a list after 100; no letter is cut in half |
| `whatCannotBeSeenSaysNothing` | Then there is no `about` |

## DesignReplyTest

The reply of `build`, for an AI that has only named the design.

| Test | What it checks |
|---|---|
| `theLastLineSaysWhichPartItWas` | The file, the part and how many there are |
| `aPartThatIsFinishedLeadsToTheNextOne` | Not after the last one |
| `whenTheTimeIsUpItIsToBeCalledAgain` | `build_design`, with the same arguments, also when only helper blocks are left |
| `whatIsInTheWayIsTakenAwayOrStays` | Without a word about `open`, which only the file could have |
| `whatTheFileDoesNotNameGoesToBuild` | What the AI adds goes into a call of `build` |
| `noNextStepLeadsToBuildWithTheArgumentsOfTheOther` | For each reason that keeps a block out, and each reason to stop |
| `anErrorKeepsItsCode` | Its reason and its hint name `build_design` |
| `whenAnotherBuildingIsRememberedTheStepsLeadToThisOne` | How to remember this one instead |
| `whatIsWrongWithTheBlocksIsForTheUser` | An unknown block: with the lines of the part |
| `whatIsWrongInADesignOfItsOwnTheAiCorrects` | The same in a file that it has written: with `write_design` |
| `whenThePlaceIsTooFarAwayThePlayerComesCloser` | The error of `build` stays as it is, and says nothing about the file |
| `aPlaceOutsideTheWorldIsAMatterOfTheNumbers` | The hint is about x, y and z and not about the file |

## OwnDesignTest

A design that the AI wants to save.

| Test | What it checks |
|---|---|
| `aNameHasSmallLettersDigitsAndTheEnding` | Up to 32 of them |
| `anyOtherNameIsRefused` | Capitals, spaces, other scripts, a missing ending, one that is too long, and paths that lead elsewhere |
| `theReplySaysHowLargeItIs` | Its parts, blocks and box, and whether it has replaced another one |
| `anotherOneWithThisNameStays` | The hint has both ways to go on |
| `aDesignIsWrittenOrDeletedAndNotBoth` | `remove` together with `blocks` or `replace` is refused |
| `withoutBlocksNothingIsDeletedByMistake` | The hint has both ways to go on |
| `whatCannotBeReadAgainIsRefusedWithItsLine` | A line without a place, a wrong heading, and a part without blocks |

## DesignWriterTest

The files of the AI, in a real folder.

| Test | What it checks |
|---|---|
| `theFileHasWhatTheAiHasWritten` | Word for word, and `read_design` finds it |
| `oneThatIsThereIsOnlyReplacedWhenTheAiSaysSo` | Without `replace` it stays as it is |
| `theDesignsOfTheUserStayAsTheyAre` | One with the same name in the other folder |
| `theAiDeletesItsOwnDesignsAndNoOthers` | One that there is not, one of the user, and a path that leads to it are refused |
| `aLinkIsReplacedAndNotFollowed` | What it leads to stays as it is |
| `whatIsRefusedWritesNothing` | Not even the folder |
| `whenTheFileCannotBeWrittenTheErrorSaysSo` | It does not tell where the folder is on this computer |
| `whenTheFileCannotBeDeletedTheErrorSaysSo` | The same |

## DesignFolderTest

The files of the user and of the AI, in real folders.

| Test | What it checks |
|---|---|
| `theFolderIsMadeSoThatTheUserFindsIt` | Reading makes nothing, and what is there already stays |
| `whenTheFolderCannotBeMadeTheGameGoesOn` | A file with its name stays as it is |
| `filesAndFoldersAreListedInTheOrderOfTheirNames` | Also with the ending in capitals |
| `theDesignsOfTheAiAreListedWithThoseOfTheUser` | In the order of their names, each marked |
| `ofTwoWithTheSameNameThatOfTheAiCounts` | Listed once, also when that of the user is a folder; without the one of the AI, that of the user counts again |
| `aDesignOfTheAiThatCannotBeReadIsNoMatterForTheUser` | To look at and to build: the hint leads to `write_design` |
| `besideTheDesignsOfTheAiNothingElseIsRead` | A file that is not finished, a folder and a link |
| `whatIsNoDesignIsPassedOver` | Other endings, hidden files, folders in a folder, and a folder that is named like a file |
| `nothingOutsideOfTheFolderCanBeRead` | Ways with `..`, whole paths, and other ways of writing a name that there is |
| `linksAreNotFollowed` | To a file and to a folder, also within a folder |
| `aNameCanBeWrittenInAnyLanguageAndWithSpaces` | It is found again as it was told, with quotes that have become others |
| `aFileIsReadWithItsPartsOrOneOfThem` | A part that there is not is refused |
| `aChangedFileIsReadAnew` | The next call has the new blocks |
| `aPartIsFoundToBeBuilt` | With how many parts there are; the only one need not be named |
| `whatCannotBeBuiltIsNotFound` | No part, a part or a name that there is not, and a file with a mistake |
| `aMistakeInOnePartDoesNotKeepTheOthersFromBeingBuilt` | Looking at the whole file is refused with the line |
| `aFileThatIsNoTextIsToldWithItsReason` | It does not hide the others |
| `aFileThatIsTooLargeIsNotRead` | 1 MiB is fine, and one byte more is not |
| `whenTheFolderCannotBeReadTheErrorSaysSo` | It does not tell where the folder is on this computer |
