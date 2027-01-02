# 拍照（`core/picturing`）

## PictureTargetTest

AI 可以要求什麼。

| 測試 | 檢查什麼 |
|---|---|
| `withoutUpItIsFromTheEyes` | 省略 `up` 或寫 0 時從眼睛拍，寫 1 時從上空拍 |
| `theCameraGoesUpOnlySoFarAndNeverDown` | 接受 0 和 64，拒絕 65 和 -1 |
| `aBlockInPlaceOfTheCameraIsNamed` | 錯誤會寫出是什麼方塊，提示說換一個 `up` |

## ViewTest

鏡頭看向哪裡。

| 測試 | 檢查什麼 |
|---|---|
| `turnsToTheMiddleOfTheBlockAsMinecraftCounts` | 看向南、西、東、北和東南方的方塊時的角度和方向 |
| `looksDownAndUp` | 往下和往上 45 度 |
| `straightDownAndUpTheTopIsNorth` | 方塊在鏡頭正下方或正上方時，照片上方是北方 |
| `countsTheWayToTheMiddleOfTheBlock` | 距離算到方塊的正中間，三個軸都算 |

## PictureSizeTest

照片有多大。

| 測試 | 檢查什麼 |
|---|---|
| `aLargeWindowIsMadeSmallerInTheSameShape` | 1920 × 1080 變成 853 × 480；直立的視窗還是直立的 |
| `aSmallOneStaysAsItIs` | 320 × 240 和 854 × 480 維持原樣 |
| `noSideIsEverNothing` | 視窗極寬時，照片至少還有一列像素 |

## ExposureTest

什麼時候拍。

| 測試 | 檢查什麼 |
|---|---|
| `waitsUntilEverythingHasBeenDrawnForAMoment` | 全部畫好要維持 250 毫秒 |
| `startsAnewWhenMoreIsFound` | 中間又有東西還沒畫好時，重新計時 |
| `afterAWhileItIsTakenAnyway` | 過了 5 秒就拍，算不完整 |
| `whatHasOnlyJustBeenDrawnThenIsNotSureToBeAll` | 那時才剛全部畫好 100 毫秒，也算不完整 |

## ShotTest

回傳內容怎麼說明照片。

| 測試 | 檢查什麼 |
|---|---|
| `tellsWhereThePlayerStandsWhereTheCameraLooksAndTheTime` | 位置、方向、距離、時段和天氣 |
| `tellsWhereTheCameraIsWhenItIsAbove` | 從上空拍時還有 `camera=` |
| `outsideTheOverworldThereIsNeitherTimeNorWeather` | 不在主世界時省略這兩項 |
| `tellsWhatIsMissing` | `incomplete` 和 `not_loaded` 各有提示；兩個都有時，提示是靠近一點 |
