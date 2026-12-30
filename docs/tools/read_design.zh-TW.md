# read_design

讓 AI 看檔案裡的設計，包括使用者放在資料夾裡的，和 AI 自己用 [write_design](write_design.zh-TW.md) 存的：有哪些、多大、裡面有什麼。它只看不蓋，要蓋用 [build_design](build_design.zh-TW.md)。

## 資料夾

在遊戲資料夾裡的 `wayfarer/designs`，所有世界共用。遊戲啟動時，模組會自己建好。使用者把文字檔放進去，檔名要以 `.txt` 結尾：

```
wayfarer/designs/house.txt
wayfarer/designs/school/01-gate.txt
wayfarer/designs/school/02-library.txt
```

- 一個檔案就是一份設計。
- 一個資料夾是分成好幾個檔案的一份設計。這些檔案的座標都從同一點算起，所以蓋出來會對齊。
- 每次呼叫都會重新讀檔，改了檔案馬上就算數。
- 這些會略過：其他副檔名、名稱以句點開頭的、資料夾裡的資料夾，以及連結。
- AI 的設計放在[另一個資料夾](write_design.zh-TW.md#檔案在哪裡)。那裡有檔案跟這裡同名時，以 AI 的為準。

### 檔案怎麼寫

內容跟 [build](build.zh-TW.md#設計的寫法) 的 `blocks` 一樣。座標可以從任何一點算起，例如建築的一個角，因為 `build_design` 會把它移到要蓋的地方。

```
# A hut. Its door is in the north.
# build 1: the walls and the roof
cobblestone at=0..4,0..3,0..4
open at=1..3,0..2,1..3;2,0..1,0
# build 2: the door
oak_door[facing=south] at=2,0,0
```

- `# build 1`、`# build 2` 這樣的標題把檔案分成好幾段，要照順序編號，因為一次呼叫最多蓋 4,000 塊。有標題時，所有方塊都要寫在標題下面。沒有標題的檔案就是一段。
- 其他以 `#` 開頭的行是說明，會用 `about` 告訴 AI：寫在第一個標題前面的，說的是整份設計；寫在標題下面的，說的是那一段。標題的編號後面寫的字，也是那一段的說明。
- 最大 1 MiB，要存成 UTF-8 的純文字。

## 參數

兩個都可以省略。

| 名稱 | 意思 |
|---|---|
| `design` | 檔案或資料夾的名稱，照回傳寫的填。省略時列出全部 |
| `part` | 要看檔案的哪一段，會列出每一塊方塊 |

## 回傳內容

沒有參數時：

```
OK designs=2
- folder design="school" files=37
- file design="house.txt" parts=1 blocks=96 at=0..4,0..4,0..4 about="A hut"
```

資料夾：

```
OK design="school" files=37 blocks=539586 at=0..500,0..64,0..500 hint="give build_design the same x, y and z for all of these files, so that they fit together"
- file design="school/01-gate.txt" parts=3 blocks=2837 at=228..272,0..17,489..500
- ...
```

檔案：

```
OK design="school/24-tea-house.txt" parts=4 blocks=2753 at=235..265,0..12,19..41
- part n=1 blocks=915 at=237..263,0..5,20..40 kinds=bamboo_planks:279,green_terracotta:234,birch_planks:217,glass:50,dark_oak_planks:43 more_kinds=6
- ...
- part n=4 blocks=8 at=248..252,1..2,21..39 kinds=dark_oak_door:8
```

其中一段，列出所有方塊：

```
OK design="school/24-tea-house.txt" part=4 parts=4 blocks=8 at=248..252,1..2,21..39
blocks
- dark_oak_door[facing=south] at=248..249,1,21;251..252,1,21
- dark_oak_door[facing=north] at=248..249,1,39;251..252,1,39
```

| 鍵 | 意思 |
|---|---|
| `designs`、`files`、`parts` | 有幾份設計、幾個檔案、幾段 |
| `blocks` | 總共幾塊方塊。一扇門或一張床算一塊 |
| `at` | 占的範圍，用的是檔案裡的座標 |
| `kinds` | 數量最多的 5 種方塊，以及各有幾塊 |
| `more_kinds` | 另外還有幾種 |
| `about` | 檔案裡寫的說明：最多 2,000 個字元，在清單裡是 100 個 |
| `saved` | AI 自己存的設計是 `true`；使用者的省略 |
| `unreadable` | 清單裡某個檔案讀不懂的原因，會寫出是哪一行。其他檔案照樣列出 |
| `cut` | `true` 表示後面還有：一次最多列 150 個檔案或段落，一段的方塊最多列 30,000 個字元 |

名稱和說明會保留空白，並放在引號裡。裡面的 `"` 會換成 `'`，跟[筆記](read_notes.zh-TW.md#文字)一樣。

## 讀不到的東西

AI 給的名稱只會拿來和資料夾裡現有的檔名比對，不會變成路徑，所以不管寫什麼，都讀不到其他檔案。連結會通往別的地方，所以略過；`designs` 資料夾本身可以是連結。

## 錯誤

- `INVALID_ARGUMENT`
  - 沒有這個名稱的設計。提示會列出有哪些名稱。
  - 沒有這一段，或寫了 `part` 卻沒有指定檔案。
- `NOT_READ`
  - 檔案的內容不是看得懂的設計。原因會寫出是哪一行；牽涉到好幾行時，寫出那一段是第幾行到第幾行。提示會說使用者可以怎麼改；是 AI 自己存的，就請它用 `write_design` 重寫。
  - 資料夾讀不了。
- `PAUSED`：暫停時。

不在世界裡，或[玩家正在戰鬥](README.zh-TW.md#自己還手)，也可以用。

## 測試

規則由 `DesignFolderTest`、`DesignFileTest`、`DesignsTest` 和 `DesignReportTest` 檢查。[BuildDesignGameTest](build_design.zh-TW.md#測試) 在遊戲裡檢查模組有沒有建好資料夾，以及不在世界裡時的回傳內容。
