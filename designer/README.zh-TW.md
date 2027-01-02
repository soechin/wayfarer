# Wayfarer Designer

[English](README.md)

在專案根目錄執行，使用 Python 3.10 以上版本。Designer 只用標準函式庫，會寫入本機檔案，不會啟動遊戲。

```sh
python3 designer/designer.py list
python3 designer/designer.py generate sakuragi-academy
python3 designer/designer.py validate --all
python3 designer/designer.py draw sakuragi-academy
python3 designer/designer.py world sakuragi-academy
```

[折城](projects/folded-city/README.zh-TW.md)占地 241 × 241 格，高 223 格。把指令中的主題換成 `folded-city` 即可。專案說明列出步行路線、三組自動門與燈號操作，以及完工後的注水位置。

[小生產線](projects/smelting-line/README.zh-TW.md)是給生存模式玩家用的小工廠，主題名稱是 `smelting-line`。倒進去的東西會自己分類、燒製，按下按鈕就做石磚。

[漏斗工廠](projects/hopper-works/README.zh-TW.md)把好幾條生產線串在一起，主題名稱是 `hopper-works`。它自己種竹子，做成燃料、竹板和箱子，再把玩家帶來的粗鐵燒成鐵錠，組成漏斗。兩座工廠共用的機器在 `components/machines.py`。

`generate`、`validate`、`draw` 和 `world` 都可以指定主題或使用 `--all`。先執行 `./gradlew build`，再於 `validate` 加上 `--wayfarer`，就能核對遊戲方塊與物品，並由 Java 解析器驗證兩組原點。

| `designer/` 下的目錄 | 用途 |
|---|---|
| `projects/<主題>/` | 編輯主題原始碼、配色、說明和專屬圖面 |
| `designs/<主題>/` | 給 `read_design` 與 `build_design` 使用的 UTF-8 施工文字檔 |
| `drawings/<主題>/` | 從施工資料繪製的 SVG 圖面 |
| `reports/<主題>/` | `build-order.json` 全域段號、`materials.csv` 材料統計，以及 `world` 產生的存檔 `<主題>.zip` |

原始碼交給 Git 管理，後三項由 Designer 在本機生成。要在遊戲中使用施工資料，可以讓遊戲目錄下的 `wayfarer/designs` 符號連結直接指向本專案的 `designer/designs`，或將生成的主題資料夾複製到遊戲的 `wayfarer/designs` 目錄。Wayfarer 會略過這個目錄內的符號連結。

生成時會先檢查暫存檔，通過後才替換該主題有變動的檔案。直接改輸出檔的內容會在重新生成時被取代。要改櫻城學園的說明，請編輯[中文原文表](projects/sakuragi-academy/README.zh-TW.md)，裡面有每棟的介紹、共用座標說明和圖面標籤。

## 蓋好的世界

`world` 會寫出 `reports/<主題>/<主題>.zip`，這是原版遊戲的存檔，整個主題已經蓋好。執行前要先 `generate`，並用 `./gradlew build` 讓專案目錄裡有遊戲檔案，程式從那裡得知版本。把壓縮檔解到遊戲的 `saves` 目錄，確認 `saves/<主題>/level.dat` 存在，就能像其他世界一樣打開。遊戲版本要和 [gradle.properties](../gradle.properties) 裡的相同。檔案由 Python 直接寫出，不會動到遊戲目錄裡的任何世界，每次執行只替換這個壓縮檔。

主題蓋在 Y=63 的平坦草地上，入口在 X=0、Z=0。玩家從入口前方 16 格開始，主題設了 `start` 就從那裡開始，創造模式、可用指令、難度為和平。設了 `survival=True` 的主題則是生存模式、普通難度。`manual` 列出的水已經放好，容器裡有主題指定的東西，牌子上也有字。牌子上了蠟，點到時不會打開編輯畫面。地獄和終界是一般的樣子。

樓梯、柵欄、圍牆、玻璃片、欄杆和紅石粉的形狀留給遊戲決定，遊戲第一次載入區塊時會補好。紅石在下一刻開始運作，漏斗會等它一秒。所以不透過遊戲、直接讀檔案的檢視工具會看到它們沒有連在一起。

## 施工

用 `read_design` 顯示的檔名和檔內段號施工，同一主題所有檔案使用相同的世界原點。櫻城學園占地 501 × 546 格，其中南邊 45 格是校門外的馬路和商店，地板比地面高一格。若地面方塊在 Y=63，把原點設在 (-250, 64, -500)，南門中心就會在 (0, 64, 0)。完工後要在噴泉和泳池注水，位置見報表中的 `manual`。

施工檔的格式沒有地方放牌子上的字，所以每段方塊前面會有註解，例如 `# sign 247,3,75: 櫻城學園 | 中央圖書館`，寫著哪塊牌子要寫什麼，直線隔開各行。照檔案蓋的人要在蓋好後自己寫上去，AI 用 `write_text`。位置要加上原點。容器裡一開始有什麼也寫在註解裡，例如 `# holds 4,7,9: 0 18 cobblestone | 1 1 paper Filter`，依序是第幾格、多少個什麼，有名字的話再加上名字。合成器要關閉的格子寫 `closed`。`materials.csv` 只統計方塊。`section` 取出的文字不含這些註解，牌子的字請看施工檔。

學園圍牆（`36-perimeter.txt`）從南校門沿牆順時針施工。折城長梯（`23-long-ascent.txt`）從梯腳起分四段，依序到達標高 30、50、70、90。如果這兩份檔案有用舊順序蓋到一半的，重新生成後請從該檔第 1 段接著蓋。符合設計的方塊會算作已完成。

若要將純文字交給 `build`，可用全域段號取出一段，或匯出全部到新目錄。第二個指令還會印出換算後的注水座標。

```sh
python3 designer/designer.py section sakuragi-academy 1 --origin -250 64 -500
python3 designer/designer.py section sakuragi-academy --export site --origin -250 64 -500
```

## 新增主題

建立 `designer/projects/pier/__init__.py` 並定義專案。Designer 會依目錄名稱自動找到主題。名稱使用英文小寫與數字，字詞間可用連字號或底線。每次呼叫生成函式時，都依施工順序產生新的建築物件。

```python
from components.blocks import Part
from core.project import Project


def parts():
    deck = Part("deck")
    deck.tile(0, 0, 6, 2, "oak_planks")
    deck.marker("landing", 6, 0, 1)
    yield deck


project = Project(parts, width=7, depth=3, entrance=(0, 0, 1),
                  descriptions={"deck": "A pier with a landing at the east end."})
```

用同一個指令前綴執行 `generate pier` 和 `draw pier`。預設會畫俯視圖、南立面。也可以像櫻城學園一樣提供自己的 `draw` 函式。設定 `entrance` 和 `marker` 可以檢查通行。`start=(3, 0, 1)` 指定存檔世界裡玩家從哪一格地板開始。多樓層建築請用 `floor(block, y)` 指定能行走的樓板。`deck.sign(6, 2, 1, "south", "碼頭", "上船處")` 會在北邊那格方塊上掛一塊兩行字的牌子，給站在南邊的人看。`deck.fill(3, 1, 1, Stack(0, "bread", 5))` 會在那個容器的第一格放五個麵包。方塊可以帶任何狀態，例如 `repeater[facing=west,delay=2]`。實際放置仍需在遊戲中確認。

沿著路線施工時，用 `part.runs[x, z] = n` 給每個放方塊或床尾的直行編號。例如一段樓梯、休息平台和下方支柱都用同一個編號，就會一起施工。Designer 按編號由小到大把相鄰的幾組合成一段，每組都須符合單段的跨度和放置次數上限。可用 `part.batch` 單獨調低這棟建築每段的放置次數上限。門仍在最後安裝。

## 測試

執行 `python3 -B -m unittest discover -s designer/tests -t designer` 可測試 Python 的部分。

只有遊戲才知道的事，由 `gametest` 裡的測試檢查。它們會用 `python3` 執行 Designer，再打開寫出來的存檔。這些測試和模組的遊戲測試分開，改了 Designer 或主題之後再執行：

```sh
./gradlew runDesignerTests
./gradlew runDesignerTests -Pdesigns=HopperWorks,SmeltingLine
```

| 測試 | 檢查什麼 |
|---|---|
| `FinishedDesign` | 學園的每一格和每塊牌子上的字都和施工檔相同 |
| `SmeltingLine` | 小生產線的機器會運作，並清點做出來的東西 |
| `HopperWorks` | 對漏斗工廠做同樣的檢查 |

新的測試要加進 `gametest/resources/fabric.mod.json` 的清單。
