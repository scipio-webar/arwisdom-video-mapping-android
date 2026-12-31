# ARWISDOM Video Mapping Premium (Android) — User Manual / 使用手冊

**Version / 版本:** `v1.0.5` (`com.arwisdom.videomapping`)  
**APK Filename / 安裝檔名稱:** `ARWISDOM-VideoMapping-Premium-v1.0.5.apk`  
**Platform / 平台:** Android 8.0+ (API 26+) · OpenGL ES 3.0 · Media3 ExoPlayer · Camera2 API  
**Supported Media / 支援格式:**
- **Video / 影片:** Up to **4K UHD / DCI 4K (`4096×4096` @ 60fps)** — Landscape (`3840×2160`) & Portrait (`2160×3840`), **`.mp4`**, **`.avi`**
- **Live Video / 即時串流:** **Live Camera** (Back & Front Camera2 zero-copy GPU stream)
- **Animation & Image / 動圖與圖片:** **Animated `.gif`**, `.png`, `.jpg`, `.webp`
- **3D CAD & Stage Blueprint / 3D 模型與底圖:** **`.stp` / `.step`** (ISO 10303-21 CAD) & **`.jpg` / `.png`** (auto-fit to screen)
- **Show Audio / 演出音訊:** **`.mp3`**, **`.wav`** (PCM), `.aac`, `.m4a`, `.ogg`, `.flac`

---

## English User Manual

### 1. Installation
1. Download **`ARWISDOM-VideoMapping-Premium-v1.0.5.apk`** onto your Android phone or tablet.
2. Open the downloaded `.apk` file. If prompted, enable **Install unknown apps** for your browser or Files app, then tap **Install**.
3. Launch **ARWISDOM Video Mapping** from your home screen.

---

### 2. Interface Overview (Landscape & Portrait)
The app automatically adapts to both **Landscape** and **Portrait** orientations:
- **Landscape Mode:** Projection canvas on the left, collapsible Inspector panel on the right.
- **Portrait Mode:** Projection canvas on top, collapsible Inspector panel docked at the bottom—ideal for mapping vertical **9:16** signage, pillars, and doorways.

#### Top Studio Toolbar
| Button | Function |
| :--- | :--- |
| **`+ Quad`** | Add a 4-corner perspective-warped quad surface. |
| **`+ 9:16`** | Add a vertical **9:16 Portrait** quad preset for portrait videos. |
| **`+ Cone`** | Add a pre-curved **6×6 conical mesh** (pinched apex & arched base) for cones and lampshades. |
| **`+ Sphere`** | Add a pre-curved **6×6 spherical dome mesh** for globes, spheres, and domes. |
| **`+ Poly`** | Add a **freeform textured polygon** for irregular silhouettes (double-tap any edge to insert vertices). |
| **`+ Tri`** | Add a 3-corner triangle facet for geometric / low-poly 3D objects. |
| **`+ Circle`** | Add a perspective-warped circular / elliptical surface. |
| **`+ Mask`** | Add an opaque black cutout polygon (double-tap any edge to add vertices). |
| **`STP/JPG`** | Upload a **`.stp`/`.step` 3D CAD model** or **`.jpg`/`.png` object photo** — automatically fits to screen and creates an aligned `6×6` fine-tunable mesh. |
| **`MP4/AVI/GIF`** | Assign a 4K `.mp4`, `.avi`, animated `.gif`, or image to the selected surface. |
| **`Live Cam`** | Stream your device's **Back or Front Camera** live onto the selected surface with full GPU warping. |
| **`MP3/WAV`** | Load a synchronized `.mp3` or `.wav` show soundtrack. |
| **`Play / Pause`** | Start or pause all video surfaces, animated GIFs, shaders, and show audio simultaneously. |
| **`Test Grid`** | Toggle the global **Calibration Grid** inside all surfaces for surface alignment. |
| **`Stage Grid`** | Toggle the full-screen **16×9 Stage Alignment Grid, Center Crosshair & 5% Safe Frame** (auto-hidden in Output / HDMI mode; snaps when `Snap` is ON). |
| **`Snap`** | Toggle magnetic vertex & center-line snapping when dragging control points. |
| **`Save / Load`** | Export or import your complete mapping project as `.json`. |
| **`Inspector`** | Show or hide the Inspector panel. |
| **`Output`** | Enter immersive **Fullscreen Output Mode** (hides all UI chrome and system bars). Tap **EXIT OUTPUT** in the top-right corner to return. |

---

### 3. Mapping Cones, Spheres, Irregular Objects & STP/JPG Blueprints
1. **Upload `.stp` (3D CAD) or `.jpg` (Photo) & Auto-Fit:**
   - Tap **`STP/JPG`** in the toolbar (or **Upload .STP / .JPG** under **STAGE BLUEPRINT** in the Inspector).
   - For **`.stp` / `.step`** files, the app extracts 3D `CARTESIAN_POINT` geometry, projects it with true aspect ratio, auto-fits it to the stage, and generates a `6×6` warp mesh directly over the silhouette.
   - For **`.jpg` / `.png`** photos, the image auto-fits to the screen and spawns an aligned `6×6` warp mesh so you can drag individual mesh points to fine-tune curvature.
   - Adjust **Guide Alpha** or toggle **Show Blueprint Guide** in the Inspector (the blueprint is automatically hidden in **Output** and **HDMI Projector** modes).
2. **Curved Surfaces (`+ Cone` / `+ Sphere` / `6×6` & `8×8` Mesh):**
   - Use **`+ Cone`** or **`+ Sphere`** for instant curved `6×6` meshes, or switch any Quad under **WARP MESH GRID** between `1x1`, `2x2`, `3x3`, `4x4`, `6x6`, and `8x8` (up to 81 control points).
3. **Irregular Shapes (`+ Poly` & `+ Mask`):**
   - Double-tap any edge of a **Polygon** or **Mask** on the stage to insert a new vertex.
   - Select any vertex and tap **Remove Selected Vertex** in the Inspector to delete it (minimum 3 points).

---

### 4. Loading 4K Video, Animated GIFs, Live Camera & Auto Alpha Background Remover
- **4K Video (`.mp4` / `.avi`) & Animated `.gif`:**
  1. Select any non-Mask surface and tap **`MP4/AVI/GIF`**.
  2. For videos, adjust **Mute Video Audio** and **Speed (`0.25x` – `2.00x`)** in the Inspector.
- **Live Camera Stream (`Live Cam`):**
  1. Tap **`Live Cam`** in the toolbar (or **Back Cam / Front Cam** in the Inspector) and grant Camera permission when prompted.
  2. The live camera feed renders zero-copy on the GPU—you can warp it onto cones, spheres, polygons, or quads in real time.
- **Automatic Alpha Channel Background Remover (`AUTO ALPHA BG REMOVER`):**
  1. Select a surface with a video, live camera, or GIF.
  2. Toggle **`AUTO ALPHA BG REMOVER`** ON in the Inspector to immediately make the background transparent on the GPU (60fps).
  3. Choose the keying mode that best matches your footage:
     - **`Auto`**: Automatically samples the frame's corner background color and removes it—works on any solid studio color.
     - **`Black`**: Removes black/dark backgrounds (ideal for motion graphics & bare-eye hologram effects).
     - **`Green` / `Blue`**: Real-time chroma key with automatic green/blue edge spill suppression.
     - **`White`**: Removes bright/white studio backgrounds.
  4. Fine-tune **`Key Cutoff`** to dial in crisp edges.
- **Show Audio Track (`.mp3` / `.wav`):**
  - Tap **`MP3/WAV`** to load a looping soundtrack synced with global **Play / Pause**, with **Audio Vol** and **Mute Show Audio** controls in the Inspector.

---

### 5. Compositing, Edge Blending & HDMI Projector Output
- **Blend Modes:** Switch between **Normal** and **Additive**.
- **UV Transform:** Rotate (`0° / 90° / 180° / 270°`) or toggle **Flip H / Flip V**.
- **Color & Edge Feathering:** Adjust **Opacity**, **Brightness**, **Contrast**, and **Edge Feathering (Top / Right / Bottom / Left)**.
- **External HDMI / USB-C Projector Output & Master Calibration (`PROJECTOR` Panel):**
  - Connect a USB-C to HDMI adapter (**`HDMI LIVE`** appears automatically) or mirror your phone screen to a wireless/Miracast projector.
  - Use **PROJECTOR (SIZE · ORIENT · DIST)** in the Inspector right on your Android phone screen to adjust the entire projected output live without re-warping individual surfaces:
    - **Orientation:** `0° / 90° / 180°` (ceiling mount) `/ 270°` + **`Mirror H / Mirror V`** (rear projection).
    - **Size / Dist (`0.25x` – `2.50x`):** Scale the entire projection smoothly when moving the projector closer or farther away.
    - **Shift X / Shift Y:** Reposition the entire projection horizontally or vertically.
    - **Keystone V / Keystone H:** Correct projector tilt angle immediately. Tap **`Reset`** anytime to restore defaults.

---
---

## 繁體中文使用手冊（ARWISDOM 光雕投影映射工作室）

### 1. 安裝方式
1. 在 Android 手機或平板下載 **`ARWISDOM-VideoMapping-Premium-v1.0.5.apk`**。
2. 點擊下載完成的 `.apk` 檔案；若系統提示權限，請開啟「**允許安裝未知應用程式**」，然後點擊「**安裝**」。
3. 從主畫面開啟 **ARWISDOM Video Mapping** 即可開始創作。

---

### 2. 介面總覽（支援橫向與直向畫面）
支援 **橫向（Landscape）** 與 **直向（Portrait）** 自動旋轉：
- **橫向模式：** 左側為投影畫布，右側為屬性面板（Inspector）。
- **直向模式：** 上方為投影畫布，下方為屬性面板，適合 **9:16 直立式影片**、柱體與門框投影。

#### 頂部工具列按鈕說明
| 按鈕 | 功能說明 |
| :--- | :--- |
| **`+ Quad`** | 新增四邊形透視映射表面。 |
| **`+ 9:16`** | 一鍵新增 **9:16 直立式** 表面，專為直向影片設計。 |
| **`+ Cone`** | 一鍵新增預彎曲 **6×6 圓錐網格**（頂部收尖、底部弧形），專為圓錐體與燈罩投影設計。 |
| **`+ Sphere`** | 一鍵新增預彎曲 **6×6 球體／圓頂網格**，適合球形裝置與弧形穹頂。 |
| **`+ Poly`** | 新增 **任意多邊形影片表面**，貼合不規則輪廓（雙擊邊線可新增頂點）。 |
| **`+ Tri`** | 新增三角形表面，適合多面體與立體雕塑。 |
| **`+ Circle`** | 新增透視圓形／橢圓表面。 |
| **`+ Mask`** | 新增純黑遮罩多邊形（雙擊邊線可新增頂點）。 |
| **`STP/JPG`** | 上傳 **`.stp`/`.step` 3D CAD 模型** 或 **`.jpg`/`.png` 實物照片**，自動等比例置中貼齊螢幕並產生可微調的 `6×6` 網格。 |
| **`MP4/AVI/GIF`** | 為選取的表面載入最高 4K `.mp4`、`.avi`、**動態 `.gif`** 或圖片。 |
| **`Live Cam`** | 啟用裝置 **後鏡頭／前鏡頭即時影像串流** 作為光雕視覺來源。 |
| **`MP3/WAV`** | 載入 **`.mp3` 或 `.wav`** 現場背景配樂，與全域播放同步循環。 |
| **`Play / Pause`** | 同步播放或暫停所有影片、動態 GIF、光效與背景音訊。 |
| **`Test Grid`** | 開啟／關閉表面內部全域 **投影校正格線（Calibration Grid）**。 |
| **`Stage Grid`** | 開啟／關閉全畫面 **16×9 舞台對齊格線、中心十字準星與 5% 安全框**（投影輸出與 HDMI 模式自動隱藏；搭配 `Snap` 可吸附格線）。 |
| **`Snap`** | 開啟／關閉角點磁性吸附。 |
| **`Save / Load`** | 匯出或匯入完整專案（`.json`）。 |
| **`Inspector`** | 顯示或隱藏屬性面板。 |
| **`Output`** | 進入 **全螢幕純淨投影模式**；點擊右上角 **EXIT OUTPUT** 即可退出。 |

---

### 3. 圓錐、球體、不規則物體與 STP/JPG 底圖自動貼齊
1. **匯入 `.stp`（3D CAD）或 `.jpg`（實物照片）並自動對齊螢幕：**
   - 點擊工具列 **`STP/JPG`**（或屬性面板 **STAGE BLUEPRINT** 下的 **Upload .STP / .JPG**）。
   - 上傳 **`.stp` / `.step`** 檔案時，系統會自動解析 3D 幾何點雲與外輪廓、依正確比例置中適配畫面，並立即產生對應的 `6×6` 曲面網格供微調。
   - 上傳 **`.jpg` / `.png`** 照片時，圖片會自動等比例滿版適配螢幕並建立對齊的 `6×6` 網格，您可直接拖曳每個網格節點精修形狀。
   - 可透過 **Guide Alpha** 調整底圖透明度或切換顯示（進入 **Output** 與 **HDMI 外接投影** 時會自動隱藏底圖）。
2. **曲面網格變形（`+ Cone` / `+ Sphere` / `6×6` 與 `8×8`）：**
   - 直接使用 **`+ Cone`** 或 **`+ Sphere`**，或將任意四邊形在 **WARP MESH GRID** 切換為 `1x1`、`2x2`、`3x3`、`4x4`、`6x6` 或 `8x8`（最高 81 個微調控制點）。
3. **不規則多邊形與遮罩頂點編輯（`+ Poly` / `+ Mask`）：**
   - 在畫布上 **雙擊任意邊線** 即可插入新頂點。
   - 選取頂點後點擊屬性面板的 **Remove Selected Vertex** 即可移除（最少保留 3 點）。

---

### 4. 4K 影片、動態 GIF、即時鏡頭串流與「自動 Alpha 去背」
- **4K 影片（`.mp4` / `.avi`）與動態 `.gif`：** 選取表面後點擊 **`MP4/AVI/GIF`**；影片可調整 **Mute Video Audio（靜音）** 與 **Speed（播放速度）**。
- **即時鏡頭串流（`Live Cam`）：** 點擊工具列 **`Live Cam`** 或屬性面板的 **Back Cam（後鏡頭）／Front Cam（前鏡頭）**，授權相機權限後即可將即時影像以 60fps 透視變形投影至任意形狀表面。
- **自動 Alpha 通道背景去除（`AUTO ALPHA BG REMOVER`）：**
  1. 選取已載入影片、即時鏡頭或 GIF 的表面。
  2. 在屬性面板開啟 **`AUTO ALPHA BG REMOVER`** 開關，即可於 GPU 即時去背（支援透明疊加與裸眼全息投影效果）。
  3. 可自由切換 5 種去背模式：
     - **`Auto`（自動偵測）：** 自動取樣畫面邊角背景色並智慧去背，適用各種純色背景。
     - **`Black`（黑底去背）：** 去除純黑／深色背景，最適合動態特效與光雕疊層。
     - **`Green` / `Blue`（綠幕／藍幕去背）：** 內建色鍵去背與邊緣溢色抑制（Spill Suppression）。
     - **`White`（白底去背）：** 去除純白／亮色攝影棚背景。
  4. 拖曳 **`Key Cutoff`** 滑桿即可微調去背邊緣銳利度。
- **現場配樂（`.mp3` / `.wav`）：** 點擊 **`MP3/WAV`** 載入背景音訊，並於 **SHOW AUDIO** 調整音量與靜音。

---

### 5. 混合模式、邊緣羽化與 HDMI 外接投影機輸出
- **混合模式（Blend Mode）：** 支援 **Normal（正常）** 與 **Additive（加亮疊加）**。
- **UV 旋轉與翻轉：** 支援 `0° / 90° / 180° / 270°` 旋轉與水平／垂直翻轉。
- **色彩與邊緣羽化（EDGE FEATHERING）：** 獨立調整上／右／下／左四邊柔化羽化，輕鬆完成多機拼接融合。
- **HDMI / USB-C 外接投影機與全域投影校正（`PROJECTOR` 面板）：**
  - 接上 USB-C 轉 HDMI 轉接器（自動亮起 **`HDMI LIVE`**），或透過無線螢幕鏡像投放至投影機後，可直接在手機螢幕的 **PROJECTOR (SIZE · ORIENT · DIST)** 面板即時調整整體投影輸出，無需逐一重拉表面：
    - **方向旋轉：** `0° / 90° / 180°`（吊掛倒裝）`/ 270°` 與 **`Mirror H / Mirror V`**（背投鏡像）。
    - **尺寸與投射距離（Size / Dist，`0.25x` – `2.50x`）：** 依投影機遠近即時等比例縮放整體畫面大小。
    - **水平／垂直位移（Shift X / Shift Y）：** 整體微調投影位置。
    - **梯形校正（Keystone V / Keystone H）：** 即時修正投影機仰角或側投傾斜；點擊 **`Reset`** 可一鍵歸零。
