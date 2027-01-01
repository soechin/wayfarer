# Notes (`core/notes`, `notes`)

## NotesTest

What the AI can write down, and how it is told again.

| Test | What it checks |
|---|---|
| `eachNoteHasALineInTheOrderOfTheNames` | How many there are, then one line for each; without any there is only the first line |
| `theSameNameReplacesTheText` | There is only one note of a name |
| `withoutATextTheNoteIsGone` | The others stay, and what was read before does not change |
| `aTextCannotPassForAnotherPartOfTheReply` | A text with quotes, line breaks and what looks like another note and an event stays one line between quotes |
| `aNameHasOnlySmallLettersDigitsAndUnderscores` | Capitals, spaces, dots, slashes, line breaks and other letters are refused, so a name can be no path |
| `aLongNameIsRefused` | 32 characters are fine, 33 are not |
| `aLongTextIsRefused` | 500 characters are fine, also letters that take two in Java, and 501 are not; several spaces count as one |
| `aTextThatShowsNothingIsRefused` | One of only characters that cannot be seen |
| `allNotesTogetherAreLimitedByTheLengthOfTheReply` | A reply of 8000 characters is fine, 8001 are not; one note can still be replaced or removed then. The reason names the longest of the other notes with their lengths |
| `whatIsNotThereCannotBeRemoved` | Removing a note that does not exist is refused |
| `thereAreNotesOnlyInAWorldThatCanBeToldFromOthers` | Outside a world and on a server that the game does not know there are none, each with its reason |

## ServerKeyTest

How a world on a server is known again.

| Test | What it checks |
|---|---|
| `theSameWorldHasTheSameKeyAfterARestart` | The key of a LAN world, a Realm and a server, letter by letter |
| `anotherWorldHasAnotherKey` | Another player, world, port or address gives another one, and so does the same text of another kind |
| `capitalLettersInAnAddressDoNotCount` | The same address in capitals has the same key |
| `aKeyCanBeTheNameOfAFolderWhateverIsInTheName` | It has only small letters, digits and `-`, and at most 43 of them, also with slashes, `..`, Chinese or 300 letters in the name |

## NotesNewsTest

When the AI hears that there are notes.

| Test | What it checks |
|---|---|
| `theNotesOfAWorldAreToldOnce` | How many there are, and only once |
| `aWorldWithoutNotesIsNoNews` | Nothing is told when there are none |
| `notesThatCannotBeReadAreTold` | Then it says so instead of how many, once |
| `whatTheAiHasReadIsNotTold` | Nothing is told after `read_notes` |
| `anAiThatConnectsLaterIsToldToo` | It is told once more, although the one before it has read them |
| `outsideAWorldNothingIsTold` | Neither before the first world nor after leaving one, also when it was not told yet |
| `eachWorldIsToldByItself` | After leaving a world and entering one it is told again |
| `theGameDoesNotWaitWhileTheNotesAreCounted` | The client thread can go on while the file is read |

## NotebookTest

Reading and writing the file with the notes, in a real folder.

| Test | What it checks |
|---|---|
| `withoutAFileThereAreNoNotesAndNothingIsWritten` | Reading, and removing what is not there, make no file |
| `whatIsWrittenIsThereAfterARestart` | Another notebook reads the same, with signs and Chinese; there is only the one file, and a person can read it |
| `theReplyHasWhatWasThereBefore` | Replacing and removing tell the old text |
| `theNotesAreCounted` | None without a file, and no number when the file is damaged or cannot be read |
| `whatIsRefusedChangesNothing` | A bad name and a text that is too long leave the file as it is, and make no other |
| `asManyNotesAsAllowedCanBeReadAgain` | A file that is as large as it can get is not taken for a damaged one |
| `aDamagedFileIsToldAndLeftAlone` | Half a file, one with more after its end, an empty one, other JSON, the same name twice, a comment, one that is too large, no text, and names and texts against the rules: each with its reason. Reading and removing do not change it |
| `writingKeepsACopyOfADamagedFile` | The old file is copied under the next free name, which the reply tells; not when the note itself is refused |
| `whatACrashLeftUnfinishedIsNotRead` | A half-written new file changes nothing, and the next note replaces it |
| `whenItCannotBeWrittenTheOldNotesStay` | The error says so, and the notes from before can be read |
| `whenItCannotBeReadNothingIsWritten` | Every call gives the error, which does not tell where the folder is on this computer |
| `aWorldThatIsGoneIsNotMadeAnew` | The folder of a world that was deleted is not created again |
| `eachWorldOnAServerHasAFileOfItsOwnInTheFolderOfTheGame` | Two worlds do not share their notes, nor with a save folder in the same place; reading makes no folder |
| `theUserIsToldWhereADamagedFileOfAServerIs` | The hint has the way from the folder of the game, and the copy is next to the file |
| `notesWrittenAtTheSameTimeAreAllKept` | 20 calls at once write 20 notes |

## BuildingMemoryTest

The unfinished building of a world and its file, in a real folder.

| Test | What it checks |
|---|---|
| `withoutAFileNothingIsRememberedAndNothingIsWritten` | Going on, forgetting and finishing make no file |
| `whatIsUnfinishedIsThereAfterARestart` | Another one reads the same; there is only the one file, and a person can read it |
| `helperBlocksThatAreStillThereAreKeptWithIt` | Each with its place and its id, also when no block is missing; a file without any has none |
| `whatIsFinishedIsNoLongerRemembered` | The file is gone |
| `soIsOneThatIsFoundFinished` | When the world has all its blocks, by whatever they have come there; not when some are missing or nobody knows |
| `soIsOneWhoseDesignWasChangedBeforeItWasFinished` | With a window and a doorway more |
| `finishingSomethingElseLeavesItRemembered` | Also when that stands inside of it, such as furniture |
| `aChangedDesignInTheSamePlaceReplacesIt` | The later design is remembered |
| `ofADesignThatLeavesSomeOfItOutTheReplySaysWhatIsForgotten` | Furniture in place of the house around it; not when the same design comes again |
| `oneInAnotherPlaceIsNotRememberedInstead` | The one before stays, and the reply says so |
| `forgettingTellsWhatItWas` | The reply has its place and design, and the file is gone |
| `aDamagedFileIsToldAndLeftAlone` | Half a file, an empty one, one that is too large, names that are missing, unknown or there twice, values of another kind, and a dimension, blocks or numbers against the rules: each with its reason |
| `theNextBuildingReplacesADamagedFileThatIsKept` | The old file is copied, and the reply names the copy; not when there is nothing to remember |
| `forgettingKeepsACopyOfADamagedFile` | The copy stays, and the file is gone |
| `whenItCannotBeWrittenTheReplySaysSo` | The reply stays a success with `remembered=false`, and the one before can be read |
| `whenItCannotBeReadTheAnswerSaysSo` | Going on and forgetting give the error, which does not tell where the folder is on this computer |
| `onAnUnknownServerNothingIsRemembered` | The reply says why |
| `whetherOneWillBeRememberedIsKnownBefore` | Not when another one is remembered, or on an unknown server |
| `eachWorldOnAServerHasABuildingOfItsOwn` | The file is next to the notes of that world |
| `ofSeveralAtTheSameTimeOneIsRemembered` | Of 20 calls at once in different places, one is remembered and the others hear that they are not |

## PlaceMemoryTest

The [used places](places.md) of a world and their file, in a real folder.

| Test | What it checks |
|---|---|
| `withoutAFileThereAreNoPlacesAndNothingIsWritten` | Asking, and forgetting what is not there, make no file |
| `whatIsUsedIsThereAfterARestart` | Another one reads the same, and there is only the one file |
| `aPersonCanReadTheFile` | Each place with only what there is to say of it |
| `whoeverOrdersAChangeDoesNotWaitForIt` | The client thread goes on while the disk is slow, and what was ordered in between is done as well |
| `manyChangesAreAllMadeOneAfterTheOther` | 100 places ordered at once are all there |
| `whatComesAfterAChangeThatFailsIsDoneAllTheSame` | One that fails does not stop the next one |
| `aDamagedFileIsToldAndLeftAlone` | Half a file, an empty one, one that is too large, names that are missing or unknown, values of another kind, and ids, positions or numbers against the rules: each with its reason |
| `theNextPlaceReplacesADamagedFileThatIsKept` | The old file is copied; not when there is nothing to remember |
| `whenItCannotBeReadTheAnswerSaysSo` | The error does not tell where the folder is on this computer |
| `whenTheWorldIsDeletedNothingIsWritten` | The folder of a world that was deleted is not created again |
| `asManyPlacesAsAllowedCanBeReadAgain` | A file that is as large as it can get is not taken for a damaged one |
