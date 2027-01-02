# Pictures (`core/picturing`)

## PictureTargetTest

What the AI can ask for.

| Test | What it checks |
|---|---|
| `withoutUpItIsFromTheEyes` | Without `up` and with 0 the picture is from the eyes, and from above with 1 |
| `theCameraGoesUpOnlySoFarAndNeverDown` | 0 and 64 are accepted; 65 and -1 are refused |
| `aBlockInPlaceOfTheCameraIsNamed` | The error names the block, and its hint another `up` |

## ViewTest

Where the camera looks.

| Test | What it checks |
|---|---|
| `turnsToTheMiddleOfTheBlockAsMinecraftCounts` | The angle and the direction to blocks in the south, west, east, north and southeast |
| `looksDownAndUp` | 45 degrees down and up |
| `straightDownAndUpTheTopIsNorth` | Right below and right above the camera, north is at the top |
| `countsTheWayToTheMiddleOfTheBlock` | The distance goes to the middle of the block, in all three axes |

## PictureSizeTest

How large the picture is.

| Test | What it checks |
|---|---|
| `aLargeWindowIsMadeSmallerInTheSameShape` | 1920 × 1080 becomes 853 × 480; an upright window stays upright |
| `aSmallOneStaysAsItIs` | 320 × 240 and 854 × 480 stay as they are |
| `noSideIsEverNothing` | A window that is extremely wide still gives a picture of one row |

## ExposureTest

When the picture is taken.

| Test | What it checks |
|---|---|
| `waitsUntilEverythingHasBeenDrawnForAMoment` | Everything has to be drawn for 250 milliseconds |
| `startsAnewWhenMoreIsFound` | When something is missing again meanwhile, these start anew |
| `afterAWhileItIsTakenAnyway` | After 5 seconds it is taken, as incomplete |
| `whatHasOnlyJustBeenDrawnThenIsNotSureToBeAll` | It is incomplete as well when everything has been drawn for only 100 milliseconds then |

## ShotTest

What the reply says about the picture.

| Test | What it checks |
|---|---|
| `tellsWhereThePlayerStandsWhereTheCameraLooksAndTheTime` | The position, the direction, the distance, the time and the weather |
| `tellsWhereTheCameraIsWhenItIsAbove` | From above, `camera=` is there as well |
| `outsideTheOverworldThereIsNeitherTimeNorWeather` | They are left out there |
| `tellsWhatIsMissing` | `incomplete` and `not_loaded` each have their hint; with both, it is the one to go closer |
