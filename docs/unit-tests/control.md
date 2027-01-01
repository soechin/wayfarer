# Control and pause (`core/control`)

## WaitLimitsTest

How long a call may take.

| Test | What it checks |
|---|---|
| `theAiWaitsLongerThanTheLongestCallTakes` | The launch script has the AI wait longer than the 140 seconds that a call may take, with 3 to come down first and 10 for a busy game |
| `aCallStaysInFrontForAsLongAsTheAiWaits` | The launch script has Claude Code put a call into the background only after the time for which the AI waits for it |

## ClickProgressTest

What to do in each tick while a click changes a block, as when one is placed, from what the last tick brought.

| Test | What it checks |
|---|---|
| `aBlockHasChangedOnceTheServerConfirmsIt` | Try to click until it works, then wait for the server; done only once the server has answered |
| `laterChangesDoNotDelayTheConfirmation` | Only the click has to be answered, not later changes |
| `aBlockThatCannotBeClickedEndsIt` | It ends when no click is possible for too long |
| `aChangeTheServerTakesBackIsNone` | A change that is gone when the server answers does not count |
| `aServerMayTakeTheChangeBackBeforeTheNextTick` | The same when the server has answered before the next tick |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not answer |
| `anEarlyEndTellsOfAClickWithoutAnAnswer` | When something ends the action early, the reply tells of a click that the server has not answered yet |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## InventoryProgressTest

What to do in each tick while items are moved in the inventory, such as by `equip` and `drop`, from what the last tick brought.

| Test | What it checks |
|---|---|
| `itIsDoneOnceTheServerHasMovedTheItems` | Ask the server at once, then wait until it has moved the items |
| `nothingIsMovedWhileTheScreenIsOpen` | It waits while the player has a screen open |
| `aScreenThatOpensAfterwardsDoesNotMatter` | Once the server has been asked, a screen does not hold it up |
| `aScreenThatStaysOpenEndsIt` | It ends when a screen is open for too long |
| `aServerThatDoesNotMoveThemEndsIt` | It ends when the server does not move the items |
| `onceTheServerHasBeenAskedItMayBeDone` | When it is stopped, the reason says that the items may have moved, but only once the server has been asked |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## StationProgressTest

What to do in each tick during a visit to a block with a screen, such as a furnace, from what the last tick brought.

| Test | What it checks |
|---|---|
| `theItemsAreMovedOnceTheBlockIsOpen` | Click on it, wait until it is open and a tick more, then move the items |
| `theServerGetsATickMoreThanItTookToOpenTheBlock` | It waits that long for the server to put them back |
| `theBlockWorksForAsLongAsItNeeds` | What the block does with the items takes as long as it takes, and only then it waits for the server to put them back |
| `aScreenThatIsClosedWhileTheBlockWorksEndsIt` | It ends when the screen closes while the block still works |
| `whatTheServerPutsBackIsNotDone` | It ends when they are back |
| `aScreenThatIsClosedTooEarlyEndsIt` | It ends when the screen closes too early |
| `somethingInTheWayEndsIt` | It ends when something is in the way for too long |
| `aServerThatDoesNotAnswerEndsIt` | It ends when the server does not open the block |
| `theLongestCourseEndsWithinTheMostTicks` | The slowest possible course ends exactly at the most ticks it says it can take |

## AnswerTest

Waiting for what the server tells when it was asked for something in a block with a screen, such as an anvil.

| Test | What it checks |
|---|---|
| `theNumbersGetATickMoreThanTheItems` | It waits a tick after the first sign of an answer, because the cost comes after the items |
| `aServerThatDoesNotAnswerIsNotWaitedForAnyLonger` | It ends after 5 seconds without an answer |
| `anAnswerInTheLastTickStillCounts` | The slowest answer that counts ends exactly at the most ticks it says it can take |

## LateScreenTest

How long the screen of a block or a mob is still expected after the action that clicked on it is over.

| Test | What it checks |
|---|---|
| `itIsClosedHoweverLateTheServerAnswers` | As long as the server has not answered the click, a screen that opens is closed |
| `itIsClosedWhenItOpensALittleAfterTheAnswer` | The same for a second after the answer |
| `aSecondAfterTheAnswerNoneIsExpected` | After that second it is over |
| `whatOpensAfterTheNextClickStaysOpen` | When the player has clicked again since the answer, the next screen is for that click |
| `aNextClickBeforeTheAnswerChangesNothing` | When they clicked again before it, the screen that comes with the answer is closed all the same |
| `afterAClickThatIsNeverAnsweredItIsClosedForFiveSeconds` | The server never answers a click on a mob; a screen that opens within five seconds is closed |
| `fiveSecondsAfterAClickThatIsNeverAnsweredNoneIsExpected` | After these five seconds it is over |
| `whatOpensAfterTheClickThatFollowsOneThatIsNeverAnsweredStaysOpen` | When the player has clicked on a mob again, the next screen is for that click |

## AfloatTest

When a player presses jump by themselves in water.

| Test | What it checks |
|---|---|
| `whoeverSwimsPressesJump` | At the surface, below it, and on the bottom with the head under water |
| `whoeverHasTheHeadOutOnTheirFeetDoesNot` | Not in shallow water with the head out |
| `onLandNobodyDoes` | Not on land |
| `whoeverRidesOrFliesDoesNot` | Not in a boat, on an animal or while flying |

## HoldingOnTest

When a player presses sneak by themselves on a ladder.

| Test | What it checks |
|---|---|
| `whoeverHangsPressesSneak` | On a ladder, vines and the like |
| `whereNothingIsClimbedNobodyDoes` | Not in the air |
| `whoeverStandsDoesNot` | Not at the foot of the ladder |
| `inScaffoldingItWouldTakeThemDown` | Not in scaffolding |
| `whoeverSwimsRidesOrFliesDoesNot` | Not in water, while riding or while flying |

## ControlTest

Which tools may run, which one ran last, and whether the AI plays.

| Test | What it checks |
|---|---|
| `everyToolRunsUntilPaused` | Every tool may run before the player pauses |
| `pausedAllowsOnlyStatus` | While paused only `get_status` runs; others get the `PAUSED` error |
| `resumingAllowsEverythingAgain` | After resuming, every tool may run again |
| `theTurnOfTheAiComesWhenItIsNoLongerPaused` | Whoever waits for the end of a fight that a pause has ended waits for the end of the pause, too |
| `aPauseIsWaitedForNoLongerThanTheLongestTime` | It lasts no longer than the longest time, also when the pause goes on |
| `theAiPlaysAfterACallUnlessItIsPaused` | After a call it plays, but not while the player has paused it |
| `remembersTheLastToolThatRan` | The last tool is the latest one that ran, also while paused |
| `refusedCallsAreNotTheLastTool` | A refused call does not become the last tool |

## FreeLookTest

Where the camera looks when the player turns it with the mouse during an action.

| Test | What it checks |
|---|---|
| `withoutTheMouseTheCameraLooksWhereThePlayerDoes` | It does not leave the player by itself |
| `duringAnActionItStaysAWhileAfterTheMouseHasMoved` | It looks there at once and for 3 seconds, and then where the player does; the player does not turn |
| `everyMovementCountsFromItsOwnTick` | Another movement within the 3 seconds begins them anew |
| `whenTheActionEndsThePlayerTurnsToWhereTheCameraLooks` | Once, when the action ends within the 3 seconds |
| `anActionThatBeginsMeanwhileDoesNotTakeTheCameraAway` | An action that begins within 3 seconds after a movement leaves the camera where it is |
| `oneThatBeginsLongAfterwardsDoes` | One that begins later takes it along |

## HandoffTest

Handing work to the client thread and waiting for it.

| Test | What it checks |
|---|---|
| `answersWhatTheTaskReturns` | The caller gets what the task returns |
| `throwsWhatTheTaskThrows` | The caller gets the exception of the task itself |
| `aTaskThatDidNotStartInTimeNeverRuns` | After a timeout, a task that was still waiting does nothing when its turn comes |
| `aTaskThatStartedInTimeIsWaitedFor` | A task that takes longer than the timeout is still answered once it has started |

## HudLineTest

The HUD text.

| Test | What it checks |
|---|---|
| `offWhenTheServerDidNotStart` | It says that the AI is off when the server is not running, even while paused |
| `nothingWhileTheAiDoesNotPlay` | No text before the first call, nor 30 seconds after the last one |
| `anAiThatListensIsShownFromItsFirstCallOn` | While the AI keeps a connection open, still no text before the first call, but the last tool long after it |
| `showsTheLastToolWhileTheAiThinks` | What the last tool does, while no action runs |
| `showsWhatThePlayerDoes` | What the running action does, instead of the tool |
| `whatHasJustHappenedComesBeforeWhatThePlayerDoes` | A warning replaces the action and the last tool, but not a fight, and is not shown while the AI does not play |
| `aWarningComesBeforeAFailure` | A failure replaces the action, and a warning the failure |
| `theNextCallTakesThePlaceOfAFailureAtOnce` | When the AI calls another tool, the line shows that one and not the failure before it |
| `aNoticeHasRoomOnlyWhenTheLineShowsIt` | There is room for a warning exactly when the line shows it: while the AI plays, but not in a fight or a pause |
| `aWarningFromRightBeforeAFightIsSeenAfterIt` | A fight and a pause do not use up its 2 seconds |
| `aFailureFromRightBeforeAFightOrAPauseIsNotSeenAfterIt` | A fight and a pause end a failure |
| `pausedNamesTheKeyToResume` | While paused, the key that resumes |
| `aFightNamesTheMobsAndTheKeyToStop` | While the player fights back by themselves, the mobs and the key that stops it |
| `pausedComesBeforeAFight` | It says that the AI is paused also when a fight has not ended yet |
| `aMoveTakesThePlaceOfWhatThePlayerDoesForAMoment` | What takes only a moment, such as stepping aside, replaces the action, the last tool and the fight, and they are back a second later |
| `ofAMoveAndAFailureTheLaterOneIsShown` | A failure replaces such a move, and the next move the failure |
| `aWarningComesBeforeAMove` | A warning is shown in place of a move |
| `whatThePlayerHasPickedUpIsBelowTheLine` | What the player has picked up is a second line, also in a fight |
| `whatAPlayerHasPickedUpWhoPlaysAloneIsNotShown` | There is no second line before the first call nor in a pause, and what came before then is not shown later |
| `whatComesInAFightStaysUntilAfterIt` | A fight of the player's own and one for the AI do not use up its 3 seconds |

## LastMoveTest

What the player has done last that takes only a moment.

| Test | What it checks |
|---|---|
| `itIsShownForASecondAfterIt` | It is there for a second, and gone after it |
| `theNextOneTakesItsPlaceAtOnceAndForItsWholeTime` | The next one replaces it at once and gets its own second |
| `forgetsAtOnce` | It is gone after it was told to forget |

## LootTest

What the player has picked up lately.

| Test | What it checks |
|---|---|
| `itIsShownForThreeSeconds` | It is there for 3 seconds and gone after them, and what comes later begins anew |
| `theSameItemIsCountedTogetherAndShownAnew` | The same item is counted together in its place, and each one that comes begins the 3 seconds again |
| `inAFightTheTimeDoesNotCount` | In a fight the time stands still |
| `ofManyKindsTheLastOnesAreNamed` | 3 kinds are all named; of 4, the last 3 and how many there are |
| `forgetsAtOnce` | Nothing is left after it was told to forget |

## NoticeTest

The failure or warning that the HUD shows for a moment.

| Test | What it checks |
|---|---|
| `aFailureIsShownForASecond` | It is there for a second, and gone after it |
| `aWarningIsShownForTwoSeconds` | It is there for 2 seconds, and gone after them |
| `onlyTheLastOneIsShownAndForItsWholeTime` | A new failure replaces the one before, a new warning the warning before, and each gets its whole time |
| `whatComesNextEndsAFailureButNoWarning` | When something else comes, the failure is gone and the warning stays |
| `aFailureNamesTheToolAndTheKindOfError` | What the tool was to do, and the kind of error |
| `whatTheLineTellsByItselfIsLeftOut` | A pause, an attack and lava are no failures to show |

## PlayingTest

Whether the AI is playing, also while it thinks.

| Test | What it checks |
|---|---|
| `theAiIsNotThereBeforeItsFirstCall` | It does not play before its first call |
| `aCallCountsBeforeTheNextTick` | It is there from the call on, also before the next game tick |
| `afterACallItMayThinkForAWhile` | It still plays for 30 seconds after a call |
| `anAiThatListensMayThinkForAsLongAsItLikes` | While it keeps a connection open, it plays before its first call and long after the last one, and no longer once it has gone |
| `oneThatListensIsEnough` | When one of two connections ends, it still plays |
| `theTimeBeginsWhenTheActionEnds` | That time begins when the action of the call ends |
| `aCallThatIsRefusedDoesNotCount` | A call that is refused because of the pause does not count |

## ReflexNewsTest

What the AI is told of what the player does by themselves, here of fights that it did not begin.

| Test | What it checks |
|---|---|
| `withoutAnAttackNothingIsToldOrRefused` | Without an attack there is no news, and actions can start |
| `duringAFightNoActionStarts` | During a fight every action is refused, and the reason names the mobs |
| `aFightThatGoesOnIsToldEachTime` | A fight that is not over is told again each time |
| `afterAFightNoActionStartsUntilTheAiHasBeenTold` | After it, actions are refused until the news has been told, once |
| `whatWasSentBeforeTheAiKnewStartsNoAction` | Every action that was sent together with the call that told the news is refused, and the first one after a thought is not |
| `anAiThatIsAlwaysFastIsNotRefusedForever` | 10 seconds after the news an action can start in any case |
| `whatIsSentAtOnceIsRefusedByTheRealClockToo` | A call right after the news is refused with the clock of the computer, too |
| `aSecondFightIsToldWithTheFirst` | How the last fight went is told together with one that goes on |
| `theWayOutOfLavaIsToldInTheSameWay` | Getting out of lava is told and refused like a fight, with its own error |
| `theWayOutOfDragonsBreathIsToldAsAnAttack` | Getting out of dragon's breath is told and refused with the error of a fight |
| `whatIsNotFoughtDoesNotKeepTheAiFromGoingOn` | A mob that the player does not fight is told, but nothing is refused |
| `withoutAFightNobodyWaits` | Without a fight, waiting for its end is over at once |
| `whoeverWaitsGoesOnWhenTheFightIsOver` | During one it lasts until the fight is over, and then the outcome is there to be told |
| `lavaDuringAFightKeepsTheAiWaitingUntilThePlayerIsOut` | When lava ends the fight, it lasts until the player is out. The end of the fight is told at once, and actions are refused because of the lava |
| `whoeverWaitsGoesOnAfterTheLongestTime` | It lasts no longer than the longest time, also when the fight goes on |
| `whoeverWaitsGoesOnWhenTheCallIsCancelledOrTheWorldIsLeft` | It ends when the AI cancels the call, or the player leaves the world |
| `anotherWorldBeginsAnew` | After leaving the world, nothing of it is told or refused |

## ThinkingTest

Which calls the AI has sent together, and which after it has thought.

| Test | What it checks |
|---|---|
| `aCallLongAfterTheLastAnswerComesAfterAThought` | A call 0.8 seconds after the last answer comes after a thought |
| `aCallRightAfterTheLastAnswerWasSentBeforeIt` | A call sooner than that was sent before it, however long the one before has taken |
| `aCallWhileAnotherRunsWasSentTogetherWithIt` | A call while another one runs was sent together with it |

## StareTest

How far down the player looks instead, so that they look no calm enderman in the eyes.

| Test | What it checks |
|---|---|
| `aLookThatMeetsNoEyesStaysAsItIs` | Without endermen, with one 5 blocks ahead on level ground, and with one to the side or behind, the look stays |
| `aLookAheadGoesBelowTheEyesOfOneFarAway` | At 20, 30 and 64 blocks on level ground, it goes down by at most 3 degrees, and that is enough for vanilla |
| `aLookRightIntoTheEyesGoesAsFarAsItHasTo` | At 2, 10 and 40 blocks, it goes at most about a degree farther than it has to |
| `theLookGoesUpWhenThatIsNearer` | When another enderman is lower, and from straight down; from straight up it goes down |
| `whereAllLooksMeetSomeItStays` | With eyes at every height, the look stays as it was wanted |
