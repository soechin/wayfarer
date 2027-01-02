# Leading animals into a pen (`core/penning`)

## EnclosureTest

What a pen is, who is in it, and where in it the player waits for the animal and takes the lead off.

| Test | What it checks |
|---|---|
| `isWhatIsInsideOfTheFence` | All places inside of the fence belong to it, and the gate in the fence |
| `aGapInTheFenceMakesItNoPen` | With a gap it is refused, and the error names a place that an animal gets to |
| `alsoWhenThereIsAnotherFenceAroundAll` | The same when the way out ends at another fence: the place in front of the gate must not be one inside |
| `aCarpetOnTheFenceIsNoGap` | A place on the fence that a player can jump onto is none for an animal, also from a dirt path |
| `aBlockRightBesideThatIsAStepOverTheFence` | From a block beside the fence it walks over the carpet, so that is a gap |
| `whatIsNotLoadedIsUnknown` | A place or a side of the pen that is not loaded gives its own error |
| `thePlaceHasToBeOneToStandAt` | A place in the fence is refused |
| `needsAGateThatLeadsIntoIt` | Without a gate it is refused, and so it is with one that faces along the fence, or with something in front of it. The hint says how to get one |
| `aDirtPathCanLeadUpToTheGateAndBehindIt` | A place to stand that is a little lower than the gate is one, on either side of it; a gate one block higher is none |
| `whoeverIsPastTheMiddleOfTheFenceIsIn` | A chicken right at the fence is in or out by its side of it, although the middle of its body is in the block of the fence; a cow half in the gate is not in |
| `whoeverHopsOrStandsOnASlabThereIsInAsWell` | So is one in a jump or half a block lower, but not one that stands on something high |
| `thePlayerWaitsWhereTheAnimalGetsClearOfTheGate` | The place to lead the animal in is off to the side, and none from which it would stop between the posts |
| `aSmallPenHasNoSuchPlace` | A pen of 3 by 3 has none, and one that is 1 wide and 4 deep has |
| `thePlayerWaitsOnlyWhereTheyGetTo` | A place in water is passed over, and there is none when something keeps the player from all of them |
| `ofThoseThatTheyGetToThePlayerWaitsInTheBest` | When the best place is closed off, it is the best of the others, also for a player who begins in water |
| `oneSearchTellsOfAllPlaces` | When the player gets to none of 930 places, each block around the pen is still looked at only a few times |
| `theLeadComesOffFarFromTheGate` | That is 6 blocks away from the gate, or as far as the pen goes |
| `aPenCanHaveMoreThanOneGate` | Gates in two sides are both found, with the way in from each |

## DrawingTest

Where the player stands in the pen so that the lead draws the animal to the gate, and what they do when there is no such place.

| Test | What it checks |
|---|---|
| `fromAPlaceOnTheMiddleLineTheAnimalComesRightUpToTheGate` | For an animal in front of the gate that is straight behind it, as far away as the lead is slack |
| `thePlayerHasToSeeTheGateFromThere` | Of the places, one from which the player can open the gate is taken |
| `oneBesideTheGateIsDrawnFromTheOtherSide` | For one that stands beside the gate, the place is on the other side |
| `besideAGateInTheCornerItWouldGoAroundThatInstead` | With a gate in the corner of the pen there is no such place for it |
| `thePlayerLeadsThatOneStraightAwayFromTheGateFirst` | From there it comes to the gate when the player goes back |
| `oneThatFindsNoWayToTheGateComesFromNowhere` | One behind another fence, and one in the air |

## FootprintTest

Where somebody is, seen from above.

| Test | What it checks |
|---|---|
| `isInTheBlockOfItsMiddle` | In which block somebody is, and how far from another one |
| `aMobStopsBeforeTheMiddleOfTheBlockThatItGoesTo` | How far before it, for a wide and for a narrow one |

## GateTest

A gate for whoever goes through it along its middle line.

| Test | What it checks |
|---|---|
| `hasAPlaceOnEachSide` | Which block is behind it in the pen, and which in front of it |
| `theDepthCountsFromItsMiddleIntoThePen` | How far somebody is past the middle, for two directions |
| `whoStandsInTheBlockBeforeItGetsStraightToIt` | From the block before it, with the whole body between the posts, on the right side and at its height |
| `nobodyGetsPastWhoTouchesItInItsMiddle` | The player touches it, and is hardly beside its middle |
| `whoWalksUpToItStopsInTimeToStandBeforeThePlanks` | From how far away a player who walks stops so that they do not get between the planks |
| `itClosesOnWhoIsInItsPlanks` | Who is in the way of a gate that closes, and that one who only touches the planks or stands at the fence beside it is not |
| `whoComesTowardItIsInItSoonerThanItCloses` | One that comes nearer is in the way when it gets there before the gate is closed |
| `whomItClosesOnGetsBackIntoThePenFromItsInnerSide` | Which animals between the posts are no reason to leave the gate open: those with a corner of the body in the block behind it, also in the moment in which it closes |
| `whoStandsRightBehindItIsInTheWayIn` | Who takes the room behind it that an animal needs to come in |
| `anAnimalRightBeforeItComesInAsSoonAsItOpens` | Which one is right at it, before it or in it |
| `whoWalksAlongItsMiddleLineLooksPastTheGoal` | Which way the player looks to come to the middle line and along it |

## LeadPaceTest

Going no faster than the animal follows.

| Test | What it checks |
|---|---|
| `goesOnWhileTheLeadIsSlack` | The player walks up to the distance from which the lead pulls |
| `waitsForOneThatFallsBehind` | Beyond it they wait, and go on when the lead is slack again |
| `waitsForASlowOneAsLongAsItComes` | One that comes half a block nearer in 3 seconds is waited for |
| `goesBackToOneThatDoesNotCome` | For another one they go back, up to 3 blocks, and then on |
| `givesUpOneThatNeverComes` | After 3 times they give up, for good |
| `givesUpOneThatTheyDoNotGetBackTo` | A time when they are not back at it within 10 seconds counts as one of the three |
| `givesUpOneToWhichThereIsNoWay` | So does one when there is no way back to it |

## LeadRulesTest

Which animal is taken, and what the errors say.

| Test | What it checks |
|---|---|
| `takesTheNearest` | The nearest one is taken |
| `leavesTheUnfitWhereTheyAre` | Nearer ones that are unfit are passed over |
| `withoutAnyItSaysHowToFindOne` | The error when there is none of the kind |
| `saysWhyNoneOfThemIsTaken` | It counts them by each reason, and the hint says what helps to know |
| `doesNotSetOutForOneThatIsFarAway` | One that is 32 blocks away is taken, and a farther one is refused |
| `saysWhyItPassesOverNearerOnesWhenTheNextIsTooFarAway` | When it refuses for that, it says why nearer ones are passed over |
| `goesOnWithOneOfTheKindThatThePlayerHoldsAlready` | One of the kind on the lead is no reason to refuse |
| `leadsOneAnimalAtATime` | One of another kind is, and so are several |
| `oneThatFitsThroughNoGateHasToComeOffTheLead` | For a horse on the lead the hint does not name its kind, because that would be refused as well |

## PenPlanTest

What the player does next, by what is there now.

| Test | What it checks |
|---|---|
| `fetchesTheAnimalFirst` | Outside of the closed gate, without an animal on the lead |
| `closesAGateThatIsOpenBeforeThat` | An open gate comes first |
| `closesAGateThatIsOpenAlsoWithAnAnimalOnTheLead` | So it does when one is on the lead, unless the player stands before the gate |
| `goesInAloneWhileTheAnimalWaitsOnTheLead` | Up to the gate, right at it, open it, and in |
| `closesTheGateBehindThem` | It is closed again while the animal is not at it |
| `letsTheAnimalInOnceItIsAtTheGate` | It is opened for the animal, and closed when that does not come |
| `leadsAroundAnAnimalThatWouldNotComeToTheGate` | Outside, that comes before going in, and after closing an open gate |
| `goesOutToOneThatDoesNotComeToTheGate` | The player in the pen gets out for that, unless the animal is in after all |
| `closesTheGateBehindTheAnimalBeforeItComesOffTheLead` | With the animal in the pen, the gate comes before the lead |
| `goesInToAnAnimalOnTheLeadThatIsInThePenAlready` | The player outside goes in to take it off, instead of leading it around |
| `goesOutAndClosesTheGate` | The way out, until nothing is left to do |
| `whoGivesUpOnlyClosesTheGate` | After giving up, only an open gate is left to close |

## PenReportTest

What the reply and the errors say.

| Test | What it checks |
|---|---|
| `saysWhereTheAnimalIsNow` | The reply when nobody got out |
| `tellsOfThoseThatGotOutMeanwhile` | `escaped` has a line for each |
| `tellsOfALeadThatIsNotPickedUp` | `lead_lies` is only there when one lies somewhere |
| `anErrorSaysHowThingsAre` | Where the animal is, whether it is on the lead and in the pen, how the gate is, where the player and a lead are, and who got out |
| `theLastClickOfACallIsNotConfirmed` | A gate that was clicked on just now is not called closed |

## PenRulesTest

Why the player does not begin, or gives up, whichever animal it is.

| Test | What it checks |
|---|---|
| `refusesAnAnimalThatIsWiderThanAGate` | Up to 1 block wide is fine, and a horse is refused |
| `refusesAPenWithSeveralOpenGates` | The error names them |
| `refusesAPenThatIsTooSmall` | The hint says how deep it has to be |
| `whenItDoesNotComeToTheGateItSaysHowToMakeRoom` | The hint names the gate and how much open ground it takes |
| `withoutALeadItSaysWhereToGetOne` | Craft one, or pick up the one that lies near |
| `doesNotCloseTheGateOnSomebody` | The error says why, and the hint how to close it all the same |
