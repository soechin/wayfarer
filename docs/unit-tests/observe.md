# Observation (`core/observe`)

## CompassTest

The names of directions.

| Test | What it checks |
|---|---|
| `namesTheEightPointsWithNorthAsMinusZ` | All eight points, with north as -z and east as +x |
| `picksTheNearestPoint` | A direction between two points gets the nearer one |
| `noHorizontalLengthIsHere` | Straight above or below is `here` |

## CoordsTest

How positions are written.

| Test | What it checks |
|---|---|
| `roundsDownLikeBlockPositions` | Positions round down to the block, also below zero |

## SeenPlayerTest

What the list of the other players tells.

| Test | What it checks |
|---|---|
| `whoIsInSightHasAPlaceAndTheirHealth` | The position, direction, distance and health, and `sleeping` only for who lies in a bed |
| `fartherAwayOnlyAsMuchAsTheServerTells` | A place without health, only the middle of a chunk, only a direction, or `where=unknown` |
| `theNearestComesFirstAndWhoseDistanceIsUnknownLast` | The order of the lines, by name where nothing else decides |
| `whoIsInTheWayIsNamed` | The name and place of another player, or `something`, `such as a mob` |

## TameAnimalTest

What the lists tell of a tame animal.

| Test | What it checks |
|---|---|
| `whoseItIsAndWhetherItSits` | `yours` or `tame`, and `sitting` after it when it sits |
| `onlyOnesOwnIsSaidToBeHurt` | The health is there only for one of the player's own that has lost some |

## DayTimeTest

The parts of the day.

| Test | What it checks |
|---|---|
| `eachPartFollowsTheOneBefore` | Each part begins on its first tick, and the tick before still belongs to the one before |
| `aNewDayGoesOnWithDay` | It stays `day` when the count of the ticks begins anew |
| `laterDaysAreLikeTheFirst` | The clock goes on counting after the first day |
| `countsTheDaysThatAreOver` | A day is over with its last tick |
| `isWrittenInSmallLetters` | Replies have `dusk`, not `DUSK` |

## KindIdsTest

The kinds that the AI looks for, of blocks or of mobs, and the reply.

| Test | What it checks |
|---|---|
| `idsAreSeparatedByCommas` | Spaces, `minecraft:` and a comma at the end do not matter |
| `anIdOfAnotherModKeepsItsNamespace` | `other:stone` is not `stone` |
| `whatIsNamedTwiceCountsOnce` | The same id with and without `minecraft:` is one kind |
| `asManyAsAllowedAreFine` | 8 kinds are not refused |
| `moreAreRefused` | 9 are |
| `whatIsMissingComesLast` | The reply ends with the kinds of which there are none |
| `whenAPartOfTheAreaIsUnknownTheNextStepIsToLookAgain` | With `partly_loaded`, the hint says to search again, and to go on when it stays so |
| `nothingIsSaidOfWhatIsMissingWhenAllAreThere` | That line is left out when there is something of each kind |

## MobIdsTest

Which kinds of mobs the AI can look for.

| Test | What it checks |
|---|---|
| `mobsAreFine` | Slimes and cows are not refused |
| `noneIsRefused` | A list without any id is |
| `tooManyAreRefused` | So are 9 kinds |
| `whatIsNoMobIsNamed` | One id without a mob is enough to refuse, and the reason has all of them; the hint tells how to find another player |

## BlockIdsTest

Which kinds of blocks the AI can look for.

| Test | What it checks |
|---|---|
| `blocksAreFine` | 8 kinds of blocks are not refused |
| `moreAreRefused` | 9 are |
| `noneIsRefused` | So is a list without any id |
| `whatIsNoBlockIsNamed` | One id without a block is enough to refuse, and the reason has all of them |
| `airIsRefused` | Air is refused, whatever else is named |

## BoxTest

The box that the AI wants to look into.

| Test | What it checks |
|---|---|
| `theCornersComeInAnyOrder` | In each direction either corner can be the lower one |
| `bothCornersBelongToIt` | From -1 to 1 are three blocks |
| `asManyBlocksAsAllowedAreFine` | 1000 blocks are not refused, as a cube or in a row |
| `moreAreRefusedWithTheLimit` | 1100 are, and the reason has the sides and the limit |
| `theLargestThatCanBeAskedForIsRefused` | So is the box between the lowest and the highest numbers there are, although its blocks are too many to count |
| `itsPlacesGoFromTheBottomUp` | Layer by layer from the bottom up, there from north to south, and there from west to east |
| `theLastPlaceThatCanBeAskedForIsOnlyOne` | At the highest number there is, going through the places comes to an end |
| `severalStandInOneText` | Several boxes are written with `;` between them |
| `twoOverlapWhenTheyHaveAPlaceInCommon` | Two that share a corner or one inside the other overlap, and two side by side do not |
| `theBoxAroundTwoHasBothInIt` | The smallest one, also when one is inside the other |
| `aBoxCanBeMoved` | East, up and south |
| `noNumberOfAMovedBoxBecomesTooLargeToBeReadAgain` | 99,999,999 is the largest in each direction, and very large numbers do not turn into small ones |

## BlockKindTest

How a block with its state is written.

| Test | What it checks |
|---|---|
| `aBlockWithoutPropertiesIsItsId` | Stone is `stone` |
| `whatIsNotAsUsualIsTold` | An open door that faces east is `oak_door[facing=east,open=true]` |
| `whatIsAsUsualIsLeftOut` | One like the default is `oak_door` |
| `theDistanceOfLeavesIsNotTold` | Leaves near a log and far from it are the same |

## AreaListTest

The lines about which block is where.

| Test | What it checks |
|---|---|
| `ofAirOnlyTheNumberIsTold` | A box of air has no lines |
| `aSingleBlockHasNoNumber` | One block has only its position |
| `equalNeighborsAreJoinedInAllDirections` | A box of stone is a single range, also below zero |
| `whatDoesNotFitIntoOneBoxTakesMore` | Stone around a hole or a block of dirt is told in several boxes |
| `noPlaceIsToldTwice` | Where two bars cross, the place belongs to only one of them |
| `aBoxGrowsUpOnlyAsAWhole` | A layer with a hole is not joined with the one below |
| `kindsComeInTheOrderFromTheBottomUp` | The lowest kind comes first, and one that comes again higher up has one line |
| `whatIsUnknownIsNoAirAndComesLast` | What is not loaded or outside the world does not count as air, and its lines come after the blocks |
| `theLongestReplyWithTwoKindsIsWhatTheLimitSays` | 1000 blocks without equal neighbors, far away from the middle of the world, take about 18,000 characters |
| `placesInAnyOrderAreJoined` | Single places, in whatever order, are joined into boxes from the bottom up; none are none |
| `theLongestRowOfADesignIsOneBox` | A row of 32,768 blocks, as many as a design can have, is joined without an overflow of the stack |

## AreaReaderTest

Reading the same lines, as the AI writes them to say what goes where.

| Test | What it checks |
|---|---|
| `anEntryIsABlockAndItsPlaces` | An id with a range in each direction and a single place |
| `whatInspectAreaAnswersCanBeReadAsItIs` | The lines of a reply are read as they are told, with `-`, `n=` and states |
| `anyWhiteSpaceIsBetweenTheWords` | Entries can be in one line, or the words of one in several |
| `whatDoesNoHarmIsPassedOver` | A dash, `n=`, `minecraft:` and a `;` too many, also one that stands alone; the name of another mod stays |
| `bracketsHoldHowABlockStands` | A state is read as in commands, also with spaces and a line break in it |
| `aRangeGoesInEitherDirection` | From high to low is the same as from low to high |
| `openIsNoBlock` | `open` is told apart from a block |
| `thePlacesOfAnEntryComeOneByOne` | Box by box, and each from the bottom up |
| `aTextWithoutABlockIsRefused` | Nothing, white space, only a dash and only `;` |
| `placesWithoutABlockAreRefused` | An `at=` at the beginning, or a second one behind the same block |
| `aBlockWithoutPlacesIsRefused` | A block at the end, before another block or before something other than `at=`; it is named |
| `positionsWithSpacesInBetweenAreRefused` | A position that stands alone is named, with the space on either side of the `;`, and the hint says to write all of them in one word |
| `whatIsNoPositionIsRefused` | Too few or too many numbers, fractions, dashes instead of `..`, `~`, numbers too large for the world, and an `at=` with nothing; the position is named |
| `whatIsNotWrittenLikeABlockIsRefused` | Capitals, broken brackets, other keys, commas, quotes and other letters; the word is named |
| `anIdHasNothingThatALineIsMadeOf` | Small letters, digits, `_`, `.`, `:`, `/` and `-` make an id; spaces, line breaks, brackets, quotes and `;` do not |
| `airIsRefusedAndTheHintNamesOpen` | The hint says how to leave places out, and which tools take away |
| `asManyPlacesAsAllowedCanBeRead` | 32,768 places in all lines together, those of `open` included |
| `moreAreRefusedBeforeTheyAreLookedAt` | One more is refused, and so are boxes with more places than can be counted |
| `aLongTextIsReadInOneGo` | 20,000 positions and a word of half a million letters |
| `aRefusalSaysWhichLineItIsAbout` | The line of the word, or of the block that has no places; 0 when it is about all lines, or when nothing is wrong |

## SpawnLightTest

In which light monsters appear.

| Test | What it checks |
|---|---|
| `withoutAnyLightItIsAlwaysDark` | Without light from the sky or from a block, they do at any time |
| `theFaintestLightOfABlockKeepsMonstersAway` | With a light of 1 from a block, they never do |
| `aLittleDaylightDoesNot` | A light of 7 from the sky is always dark, and one of 8 only at night |
| `theOpenIsDarkOnlyAtNight` | So is the full light of the sky |
| `aTorchLightsTheOpenAtNight` | A light of 1 from a block is enough there, too |
| `inTheNetherTheLightOfABlockHasToBeStronger` | There 7 from a block is still dark, and 8 is not |
| `theSkyOfTheEndKeepsNoneAway` | There the full light of the sky is always dark, and 1 from a block is not |
| `whereMonstersNeedItDarkerTheNightCanBeTooBright` | In a dimension with a limit below the light of the night, the open is never dark |

## DarkPlacesTest

The reply about the dark places in a box.

| Test | What it checks |
|---|---|
| `whereNothingIsDarkThereIsNone` | An empty box is `none=true` |
| `whatIsBrightEnoughIsNotTold` | A bright place is not counted |
| `whatIsAlwaysDarkComesFirst` | Also when a place that is dark only at night is nearer |
| `whatIsNotKnownIsSaidWithAndWithoutAPlace` | `partly_loaded=true` stands in the first line in both cases |
| `whatATorchAtOneWouldLightIsOnlyCounted` | Of a row of 31 places, those named are 14 blocks apart, and all are counted |
| `lightGoesAsFarUpAsToTheSide` | A place 4 to the east, 6 up and 4 to the south is far enough away, and one 5 up is not |
| `ofALongCaveOnlyTheNearestAreNamed` | Six of 101 places in a row |

## NearbyListTest

The lines about what is near.

| Test | What it checks |
|---|---|
| `nothingGivesNoLines` | Nothing near gives no lines |
| `oneLinePerKindWithTheNearestFirst` | Two pigs share one line with the count, the nearer one and the position of the other; a single cow has neither count nor others |
| `aPileCountsAsManyAsItHolds` | Piles of 20 and 3 torches make 23; a single pile of 7 coal has the count, but no others |
| `nearerKindsComeFirst` | A nearer kind is listed before a farther one |
| `heightCountsInTheDistance` | A mob 6 blocks above is farther than one 3 blocks beside |
| `sameDistanceGoesByName` | Kinds at the same distance go by name |
| `ofAKindOnlyTheNearestFewAreListed` | Of 7 logs, the 6 nearest have a position, nearest first, and all are counted |
| `aKindOfWhichThereIsNoneHasNoLine` | A kind that was looked for in vain is left out |
| `theFirstOfTwoAtTheSameDistanceComesFirst` | Things of a kind at the same distance stay in their order |

## ConditionTest

What is told of the player only when there is something to tell.

| Test | What it checks |
|---|---|
| `fullAirAndNoExperienceAreNotTold` | Neither is mentioned |
| `airIsToldInSecondsThatAreCertain` | One tick less than 15 seconds are `14s`, and less than one second is `0s` |
| `belowNothingThereIsNoAirLeft` | Vanilla counts to -20, which is `0s` as well |
| `experienceIsToldWithWhatTheNextLevelNeeds` | `level=12 xp=14/31` |
| `eitherALevelOrAPointIsExperience` | A level without points is told, and so are points before the first level |

## EffectTest

How the effects on the player are written.

| Test | What it checks |
|---|---|
| `whatIsLeftIsToldInWholeSeconds` | 1800 ticks are `90s`, and fractions of a second are rounded |
| `whatDoesNotEndLastsForever` | One without an end is `forever` |
| `eachHasALineByItsId` | In the order of the ids, whatever order they come in |
| `onlyAStrongerOneHasALevel` | Speed II has `level=2`, Speed I none |

## EquipmentTest

The lines about what the player has in their hands and wears.

| Test | What it checks |
|---|---|
| `anEmptyPlaceIsToldAsWell` | With nothing anywhere, each of the six places has a line with `none` |
| `eachPlaceTellsWhatIsThereAndWhatItIsLike` | Torches in the off hand and something worn in each place: each in its place, with its number, uses, enchantments and name |
| `ofTheMainHandOnlyTheItemIsTold` | A used pickaxe in the main hand has only its id there |

## ItemListTest

The lines about what the player carries in the inventory.

| Test | What it checks |
|---|---|
| `stacksOfAKindShareALineInTheOrderOfTheFirst` | Two stacks are counted together, and a single item has no count |
| `itemsThatWoreOutDifferentlyHaveTheirOwnLines` | Pickaxes with the same uses left share a line; another one has its own |
| `detailsComeAfterWhatIsLeftOfIt` | An enchanted bow with a name: the enchantments in the order of their ids, then the name |
| `itemsWithOtherDetailsHaveTheirOwnLines` | Potions of the same kind share a line; one of another kind or with a name has its own |
| `aNameIsOnlyAWord` | A name with a line break and `uses=9` in it stays within its value |

## DurabilityTest

When something that wears out is kept for a repair, and how far it is worn out.

| Test | What it checks |
|---|---|
| `whatIsPreciousOrEnchantedIsToBeRepairedBeforeItBreaks` | With few uses left it is kept; with one more it is not |
| `anythingElseIsUsedUntilItBreaks` | Few uses left do not matter for ordinary things |
| `aStepBeginsWithTheFirstUseThatIsNotMoreThanItsPercentage` | The steps of 20 %, 10 % and less, for 1561 and for 59 uses |

## WearNewsTest

When the AI hears that something it uses is wearing out.

| Test | What it checks |
|---|---|
| `itIsToldAtTwentyPercentAtTenAndThenAtEachPercentLess` | From the first to the last use, it is told at just these |
| `onlyWhatIsLeftNowIsTold` | What came in between is left out, and nothing is told twice |
| `afterARepairItIsToldAgain` | More uses are no news, but fewer than that are |
| `aShieldIsInTheOffHand` | A shield is told with `slot=off_hand` |
| `eachItemHasItsOwnLine` | What is in hand and what is worn each have a line, with the place where it is |
| `whatIsPutAwayIsNotToldUntilItIsUsedAgain` | Nothing is told without it, nor when it comes back as it was |
| `whatDoesNotWearOutIsNoNews` | Something without uses is not told |
| `anotherWorldBeginsAnew` | After leaving the world nothing is left to tell, and what was told may be told again |

## RoomNewsTest

When the AI hears that the inventory has no empty slot any more.

| Test | What it checks |
|---|---|
| `theLastEmptySlotIsToldOnce` | Not while one is left, and only once when it is gone |
| `itIsToldAgainAfterThereHasBeenRoom` | One empty slot in between is enough |
| `whatHasPassedByThenIsNotTold` | Nothing is told when there is an empty slot again |
| `anInventoryThatWasFullFromTheStartIsNoNews` | Without an empty slot before, there is nothing to tell |
| `anotherWorldBeginsAnew` | After leaving the world, an empty slot there does not count any more |

## WearWarningTest

When the player is warned that something is about to break.

| Test | What it checks |
|---|---|
| `whatIsAboutToBreakIsToldOnce` | It is told with 10 uses left, and not again with fewer, nor when it was put away in between |
| `afterARepairItIsToldAgain` | After it had more than 10 uses it is told again |
| `eachItemIsToldByItself` | A second item is told although the first one was |
| `whatThePlayerWouldNotSeeIsToldLater` | While the HUD line has no room for it nothing is told, and it is told once there is; a repair meanwhile counts |
| `anotherWorldBeginsAnew` | After leaving the world, what was told is told again |
| `whatDoesNotWearOutIsNotTold` | Something without uses is not told |

## FreezeNewsTest

When the AI hears that the world stands still after `/tick freeze`.

| Test | What it checks |
|---|---|
| `theBeginningAndTheEndAreToldOnce` | One line when it stops, with what does nothing then, and one when it goes on |
| `whatHasPassedByThenIsNotTold` | Nothing is told when it goes on again by the next answer |
| `anAiThatConnectsHearsOfItToo` | A new AI is told, because it knows nothing of it |
| `anotherWorldBeginsAnew` | Nothing is told of the world that the player has left |

## SkyNewsTest

What has changed in the sky since the last answer.

| Test | What it checks |
|---|---|
| `theFirstAnswerHasNoNews` | There is nothing to compare with at first |
| `aChangeIsToldOnce` | A new time or weather is told once, and not again |
| `timeAndWeatherHaveALineEach` | When both change, each has a line |
| `onlyWhatItIsLikeNowIsTold` | What came in between is left out, and what has changed back is not told |
| `whatChangedInAnotherDimensionIsToldOnTheWayBack` | No news without a sky; back under it, it is compared with the last answer there |
| `anotherWorldBeginsWithoutNews` | After leaving the world there is nothing to compare with |
