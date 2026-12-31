# ARWISDOM Video Mapping Studio (Android) — User Manual / 使用手冊

**Version / 版本:** `v1.0.2` (`com.arwisdom.videomapping`)  
**Platform / 平台:** Android 8.0+ (API 26+) · OpenGL ES 3.0 · Media3 ExoPlayer  
**Supported Media / 支援格式:**
- **Video / 影片:** Up to **4K UHD / DCI 4K (`4096×4096` @ 60fps)** — Landscape (`3840×2160`) & Portrait (`2160×3840`), **`.mp4`**, **`.avi`**
- **Animation & Image / 動圖與圖片:** **Animated `.gif`**, `.png`, `.jpg`, `.webp`
- **Show Audio / 演出音訊:** **`.mp3`**, **`.wav`** (PCM), `.aac`, `.m4a`, `.ogg`, `.flac`

---

## English User Manual

### 1. Installation
1. Download **`ARWISDOM-VideoMapping-v1.0.2-debug.apk`** onto your Android phone or tablet.
2. Open the downloaded `.apk` file. If Android prompts you, enable **Install unknown apps** for your browser or Files app, then tap **Install**.
3. Launch **ARWISDOM Video Mapping** from your home screen.

---

### 2. Interface Overview (Landscape & Portrait)
The app automatically adapts to both **Landscape** and **Portrait** orientations:
- **Landscape Mode:** Projection canvas on the left, collapsible Inspector panel on the right.
- **Portrait Mode:** Projection canvas on top, collapsible Inspector panel docked at the bottom—ideal for mapping vertical **9:16** signage, pillars, and doorways.

#### Top Studio Toolbar
| Button | Function |
| :--- | :--- |
| **`+ Quad`** | Add a 4-corner perspective-warped quad surface (16:9 / freeform). |
| **`+ 9:16`** | Add a vertical **9:16 Portrait** quad preset for portrait videos. |
| **`+ Tri`** | Add a 3-corner triangle facet for geometric / low-poly structures. |
| **`+ Circle`** | Add a perspective-warped circular / elliptical surface (arches, domes, medallions). |
| **`+ Mask`** | Add an opaque black cutout polygon to block light from windows or doorways. |
| **`MP4/AVI/GIF`** | Open Android's file picker to assign a 4K `.mp4`, `.avi`, animated `.gif`, or image to the selected surface. |
| **`MP3/WAV`** | Load a synchronized `.mp3` or `.wav` show soundtrack that plays/pauses with the stage transport. |
| **`Play / Pause`** | Start or pause all video surfaces, animated GIFs, procedural shaders, and show audio simultaneously. |
| **`Grid`** | Toggle the global **Calibration Grid** across all surfaces for quick projector alignment. |
| **`Snap`** | Toggle magnetic vertex & center-line snapping when dragging corners. |
| **`Save / Load`** | Export or import your complete mapping project (all surfaces, warp points, media & audio URIs) as `.json`. |
| **`Inspector`** | Show or hide the Inspector panel to maximize canvas workspace. |
| **`Output`** | Enter immersive **Fullscreen Output Mode** (hides all UI chrome and Android system bars). Tap **EXIT OUTPUT** in the top-right corner to return. |

---

### 3. Mapping & Warping Surfaces
1. **Select a Surface:** Tap any surface on the canvas or choose it from the **SURFACES** list in the Inspector.
2. **Perspective Corner Warp:** Drag any corner handle directly with your finger. OpenGL ES 3.0 computes an exact 3×3 inverse homography per pixel—zero diagonal shearing.
3. **Move Entire Surface:** Drag anywhere inside the selected surface to reposition it.
4. **Precision Nudge:** Use the **PRECISION NUDGE** arrow pad in the Inspector for fine micro-adjustments of the selected corner or surface.
5. **Curved Surface Mesh Warp (Quads):** Under **WARP MESH GRID**, switch from `1x1` (pure perspective) to `2x2`, `3x3`, or `4x4` to reveal interior control points for arches, columns, or curved walls.
6. **Layer Order, Lock & Visibility:** In the **SURFACES** list, use `↑ / ↓` to reorder layers (place **Masks** on top of video layers), tap the lock icon to prevent accidental drags, or tap the eye icon to hide/show a surface.

---

### 4. Loading 4K Video, Animated GIFs & MP3/WAV Audio
- **4K Video (`.mp4` / `.avi`) & Animated `.gif`:**
  1. Select a Quad, 9:16 Quad, Triangle, or Circle surface.
  2. Tap **`MP4/AVI/GIF`** in the toolbar (or the blue button under **4K VIDEO / GIF** in the Inspector).
  3. Pick any local `.mp4`, `.avi`, `.gif`, or image file.
  4. For video surfaces, adjust **Mute Video Audio** and **Speed (`0.25x` – `2.00x`)** in the Inspector.
  5. Switch back to built-in GPU shaders (**Calibration**, **Facade**, **Liquid**) anytime with one tap.
- **Show Audio Track (`.mp3` / `.wav`):**
  1. Tap **`MP3/WAV`** in the toolbar (or **Pick .MP3 / .WAV** under **SHOW AUDIO** in the Inspector).
  2. Use **Audio Vol** and **Mute Show Audio** to mix your soundtrack. It loops automatically and stays synced with the global **Play / Pause** button.

---

### 5. Compositing, Edge Blending & HDMI Projector Output
- **Blend Modes:** Switch between **Normal** and **Additive** (great for glowing overlays).
- **UV Transform:** Rotate video/GIF orientation (`0° / 90° / 180° / 270°`) or toggle **Flip H / Flip V**.
- **Color & Edge Feathering:** Fine-tune **Opacity**, **Brightness**, **Contrast**, and **Edge Feathering (Top / Right / Bottom / Left)** for seamless multi-projector soft-edge blending.
- **External HDMI / USB-C Projector Output:**
  - Connect your Android phone/tablet to a projector via USB-C to HDMI adapter.
  - The toolbar displays a green **`HDMI LIVE`** badge automatically.
  - The projector receives a **100% clean, full-frame projection output** (no handles or menus) while you continue adjusting corners live on your device screen.

---

### 6. Troubleshooting & Performance Tips
- **4K Multi-Surface Playback:** Hardware decoders on most Android devices smoothly run 1–2 simultaneous 4K streams or 3–4 1080p streams. For 4+ simultaneous video surfaces, encoding clips at **1080p H.264 `.mp4`** is recommended.
- **AVI Codecs:** Media3 natively demuxes `.avi` containers (H.264, MPEG-4, MJPEG). If an older legacy codec fails to decode, re-mux or transcode to H.264 `.mp4`.
- **Keep Screen Awake:** The app automatically keeps the screen awake during projection sessions.

---
---

## 繁體中文使用手冊（ARWISDOM 光雕投影映射工作室）

### 1. 安裝方式
1. 在 Android 手機或平板下載 **`ARWISDOM-VideoMapping-v1.0.2-debug.apk`**。
2. 點擊下載完成的 `.apk` 檔案；若系統提示安全性權限，請開啟瀏覽器或檔案管理員的「**允許安裝未知應用程式**」，然後點擊「**安裝**」。
3. 從主畫面開啟 **ARWISDOM Video Mapping** 即可使用。

---

### 2. 介面總覽（支援橫向與直向畫面）
本應用程式支援 **橫向（Landscape）** 與 **直向（Portrait）** 自動旋轉：
- **橫向模式：** 左側為投影畫布，右側為可收合的屬性面板（Inspector）。
- **直向模式：** 上方為投影畫布，下方為屬性面板，特別適合製作 **9:16 直立式影片**、柱體、門框與直式展板投影。

#### 頂部工具列按鈕說明
| 按鈕 | 功能說明 |
| :--- | :--- |
| **`+ Quad`** | 新增四邊形透視映射表面（適合一般 16:9 牆面或任意四邊形）。 |
| **`+ 9:16`** | 一鍵新增 **9:16 直立式** 表面，專為直向影片設計。 |
| **`+ Tri`** | 新增三角形表面，適合多面體與幾何立體結構。 |
| **`+ Circle`** | 新增透視圓形／橢圓表面（適合拱門、圓頂與圓形徽章）。 |
| **`+ Mask`** | 新增純黑遮罩多邊形，用於遮蔽窗戶、門洞或不需投影的區域。 |
| **`MP4/AVI/GIF`** | 開啟檔案選擇器，為目前選取的表面載入最高 4K `.mp4`、`.avi`、**動態 `.gif`** 或靜態圖片。 |
| **`MP3/WAV`** | 載入 **`.mp3` 或 `.wav`** 現場背景配樂，並與全域播放／暫停同步循環播放。 |
| **`Play / Pause`** | 同步播放或暫停所有影片表面、動態 GIF、內建光效與背景音訊。 |
| **`Grid`** | 開啟／關閉全域 **投影校正格線（Calibration Grid）**，方便現場對位。 |
| **`Snap`** | 開啟／關閉角點磁性吸附（自動對齊相鄰表面角點與畫面中心線）。 |
| **`Save / Load`** | 將完整光雕專案（含所有表面座標、影片與音訊連結）匯出或匯入為 `.json` 檔案。 |
| **`Inspector`** | 顯示或隱藏屬性面板，釋放最大編輯視野。 |
| **`Output`** | 進入 **全螢幕純淨投影模式**（隱藏所有按鈕與 Android 系統列）；點擊右上角 **EXIT OUTPUT** 即可退出。 |

---

### 3. 表面對位與變形操作
1. **選取表面：** 直接在畫布上點擊表面，或在屬性面板的 **SURFACES** 圖層列表中選取。
2. **四點透視變形：** 用手指直接拖曳四個角點。OpenGL ES 3.0 採用精準 3×3 逆單應性矩陣（Homography），不會產生對角線扭曲。
3. **移動整個表面：** 按住表面內部拖曳即可平移。
4. **微調方向鍵（PRECISION NUDGE）：** 使用屬性面板中的上下左右微調鍵，精細對齊角點或整個表面。
5. **曲面網格變形（WARP MESH GRID）：** 選取四邊形表面後，可由 `1x1`（純透視）切換至 `2x2`、`3x3` 或 `4x4` 網格，拖曳內部控制點即可貼合圓柱、弧面或曲面牆。
6. **圖層排序、鎖定與顯示：** 在 **SURFACES** 清單中點擊 `↑ / ↓` 調整上下層順序（建議將 **Mask 遮罩** 放在影片圖層上方），點擊鎖頭圖示可防誤觸，點擊眼睛圖示可暫時隱藏。

---

### 4. 匯入 4K 影片、動態 GIF 與 MP3/WAV 音訊
- **載入 4K 影片（`.mp4` / `.avi`）與動態 `.gif`：**
  1. 先選取一個四邊形、9:16、三角形或圓形表面。
  2. 點擊工具列的 **`MP4/AVI/GIF`**（或屬性面板 **4K VIDEO / GIF** 下的藍色按鈕）。
  3. 選擇本機裝置內的 `.mp4`、`.avi`、`.gif` 或圖片檔案。
  4. 若載入的是影片，可在下方調整 **Mute Video Audio（影片靜音）** 與 **Speed（播放速度 `0.25x` – `2.00x`）**。
  5. 隨時可一鍵切回內建 GPU 動態光效（**Calibration** 校正格線、**Facade** 建築光束、**Liquid** 流體極光）。
- **載入現場配樂（`.mp3` / `.wav`）：**
  1. 點擊工具列的 **`MP3/WAV`**（或屬性面板 **SHOW AUDIO** 下的選取按鈕）。
  2. 可自由調整 **Audio Vol（音量）**、**Mute Show Audio（靜音）** 或點擊右側 `✕` 清除音訊。音訊會自動無縫循環並與主播放鍵同步。

---

### 5. 混合模式、邊緣羽化與 HDMI 外接投影機輸出
- **混合模式（Blend Mode）：** 支援 **Normal（正常）** 與 **Additive（加亮疊加）**。
- **UV 旋轉與翻轉：** 一鍵旋轉影片或 GIF 角度（`0° / 90° / 180° / 270°`），或進行 **Flip H（水平翻轉）**／**Flip V（垂直翻轉）**。
- **色彩與邊緣融合羽化（EDGE FEATHERING）：** 可調整透明度（Opacity）、亮度（Brightness）、對比（Contrast）及上／右／下／左四邊獨立羽化柔邊，輕鬆實現多投影機拼接融合。
- **外接 HDMI / USB-C 投影機雙螢幕輸出：**
  - 使用 USB-C 轉 HDMI 轉接器連接投影機後，工具列會自動亮起 **`HDMI LIVE`** 標示。
  - 投影機會直接輸出 **100% 純淨無介面、無控制點的全螢幕光雕畫面**，同時您仍可在手機／平板螢幕上即時拖曳角點微調。

---

### 6. 效能建議與常見問題
- **多路 4K 播放建議：** 視裝置硬體解碼器效能而定，一般旗艦 Android 裝置可流暢播放 1–2 路 4K 影片或 3–4 路 1080p 影片；若需同時映射 4 個以上影片表面，建議轉檔為 **1080p H.264 `.mp4`**。
- **AVI 編碼相容性：** Media3 原生支援 `.avi` 容器（H.264、MPEG-4、MJPEG 等常見編碼）。若遇極舊型冷門 AVI 編碼無法解碼，建議轉存為 H.264 `.mp4`。
- **防休眠機制：** 應用程式於運作期間會自動保持螢幕常亮，避免演出中斷。
