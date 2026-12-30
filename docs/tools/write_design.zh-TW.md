# write_design

把 AI 自己的設計存成檔案。之後用 [build_design](build_design.zh-TW.md) 就能再蓋一次：在別的地方、別的世界、重開遊戲之後，或在原地把被苦力怕炸掉的補回來。它只存不蓋。用 [build](build.zh-TW.md) 蓋的東西，蓋完就不再記得設計，除非 AI 用這個工具存下來。

## 參數

| 名稱 | 意思 |
|---|---|
| `design` | 檔案的名稱，例如 `small_house.txt`：1 到 32 個小寫字母 `a` 到 `z`、數字或 `_`，後面加上 `.txt` |
| `blocks` | 整份設計，寫法跟[設計檔](read_design.zh-TW.md#檔案怎麼寫)一樣：`build` 用的那種行，用 `# build 1`、`# build 2` 這樣的標題分段，其他以 `#` 開頭的行是說明 |
| `replace` | 可省略：`true` 表示取代已經存好的同名設計 |

座標可以從任何一點算起。把建築的一個角當作 `0,0,0` 時，`build_design` 的 `x`、`y`、`z` 就是那個角要放的位置。

## 回傳內容

```
OK design="small_house.txt" parts=2 blocks=72 at=0..4,0..3,0..4 hint="to build it, call build_design with this design; its x, y and z are added to each position"
```

| 鍵 | 意思 |
|---|---|
| `design` | 名稱，給 `build_design` 和 `read_design` 用 |
| `parts`、`blocks`、`at` | 跟 [read_design](read_design.zh-TW.md#回傳內容) 說的一樣 |
| `replaced` | 取代了原本的同名設計時是 `true`；其他時候省略 |

## 檔案在哪裡

在遊戲資料夾裡的 `wayfarer/saved_designs`，一份設計一個檔案，所有世界共用。存第一份設計時才會建立這個資料夾。

- 使用者可以看、改、複製和刪除這些檔案，改了馬上就算數。AI 只能寫入，沒有工具能刪除。
- 檔案的內容跟 AI 寫的一字不差。
- [使用者的資料夾](read_design.zh-TW.md#資料夾) `wayfarer/designs` 絕不會寫入。
- 兩個資料夾有同名的檔案時，`read_design` 和 `build_design` 用的是這裡存的。使用者的那份不會變；這裡的刪掉或改名之後，就會再用使用者的。

## 名稱已經有了

沒有寫 `replace=true` 時，已經存好的同名設計會留著，這次呼叫會被拒絕。因為使用者可能改過那份檔案，它也可能是一棟建築僅存的設計。

## 不檢查什麼

遊戲裡有沒有這種方塊，以及有沒有漏寫方塊要朝哪邊。這些 `build_design` 會說，寫 `only_count=true` 時也會，並請 AI 再用 `write_design` 改好。所以這個工具不用在世界裡。一段超過 4,000 塊也照樣存，因為[用指令蓋](build.zh-TW.md#用指令蓋)時蓋得出來。

## 錯誤

- `INVALID_ARGUMENT`
  - 名稱有其他字元、太長，或結尾不是 `.txt`。
  - 設計讀不懂。原因會寫出是哪一行；牽涉到好幾行時，寫出那一段是第幾行到第幾行。
  - 已經存了同名的設計，而 `replace` 不是 `true`。
- `NOT_SAVED`：檔案無法寫入，例如磁碟滿了。原本的檔案還在。遊戲的記錄檔會有更詳細的原因。
- `PAUSED`：暫停時。

不在世界裡，或[玩家正在戰鬥](README.zh-TW.md#自己還手)，也可以用。

## 測試

規則和檔案由 `OwnDesignTest` 和 `DesignWriterTest` 檢查，存好的找不找得到由 `DesignFolderTest` 檢查。[BuildDesignGameTest](build_design.zh-TW.md#測試) 在遊戲裡存一道牆，並蓋兩次。
