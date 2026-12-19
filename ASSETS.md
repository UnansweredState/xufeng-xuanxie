# 素材清单与来源说明

本仓库**不含**任何音频二进制、成品安装包或图标素材。下列条目说明原工程内嵌素材
的生成工具、prompt 要点、音色与语言，便于按需重新生成或另行分发。

## 通用说明

- 运行时导航提示音（浏览 / 确认 / 返回 / 模式切换 / 列表到头）由 `Synth.java`
  在程序内实时合成 PCM 并写出缓存 WAV，**不占用素材文件**，无需单独准备。
- 音频资源通过资源名反射加载（`Resources.getIdentifier`）；素材缺失时 `rawId == 0`，
  代码安全跳过、不崩溃，对应播报回落系统 TTS。
- 全部素材均为原创指令生成；未使用 ffmpeg / sox / pipewire / chromium 链路转码。
- 配音 WAV 为 16-bit PCM、44100 Hz、立体声；容器为 RIFF WAVE，非压缩格式伪装。

## 一、真人配音 WAV（18 条，目录 `res/raw/`）

- **生成工具**：text_to_audio_plus（真人配音风格）
- **分组**：美式（后缀 `_us`）与英式（后缀 `_uk`）各自一套独立音色；不同角色由不同音色区分。
- **加载规则**：界面语言 `en-US` 加载 `_us`，`en-GB` 加载 `_uk`；其余语言回落 TTS。

| 文件名 | 角色 / 用途 | 口音 | 音色 | 台词底稿（英文，生成用） | 时长(秒) |
|---|---|---|---|---|---|
| voice_lingshu_us.wav | 凌枢 | 美式 | 沉稳成年男声 | Station officer Ling Shu. Railgun systems online. Holding the line. | 5.19 |
| voice_lingshu_uk.wav | 凌枢 | 英式 | 沉稳成年男声 | 同上 | 5.19 |
| voice_suyanci_us.wav | 苏砚辞 | 美式 | 清亮女声 | Su Yanci here. Signal jamming field deployed. Their attack rhythm is broken. | 5.79 |
| voice_suyanci_uk.wav | 苏砚辞 | 英式 | 清亮女声 | 同上 | 5.74 |
| voice_shenzhaoheng_us.wav | 沈昭珩 | 美式 | 低沉成年男声 | Shen Zhaoheng. Focused pulse array charging. Target locked, fire at will. | 5.51 |
| voice_shenzhaoheng_uk.wav | 沈昭珩 | 英式 | 低沉成年男声 | 同上 | 5.52 |
| voice_karen_us.wav | Karen Vey | 美式 | 果敢女声 | Karen Vey. Plasma cannon primed. Breaching through the front line. | 4.88 |
| voice_karen_uk.wav | Karen Vey | 英式 | 果敢女声 | 同上 | 4.82 |
| voice_rainer_us.wav | Rainer Thorne | 美式 | 沉稳成年男声 | Rainer Thorne. Fortress armor up. Hold the position, no retreat. | 5.05 |
| voice_rainer_uk.wav | Rainer Thorne | 英式 | 沉稳成年男声 | 同上 | 5.19 |
| voice_iris_us.wav | Iris Voss | 美式 | 冷静女声 | Iris Voss. Electromagnetic scope settled. The core unit will not escape. | 5.40 |
| voice_iris_uk.wav | Iris Voss | 英式 | 冷静女声 | 同上 | 5.43 |
| voice_neris_us.wav | Neris（敌方主脑） | 美式 | 低沉外星压迫感男声 | Neris. The dead satellites approach your world. Resistance is futile. | 5.03 |
| voice_neris_uk.wav | Neris（敌方主脑） | 英式 | 低沉外星压迫感男声 | 同上 | 5.29 |
| voice_on_us.wav | 无障碍开启播报 | 美式 | 中性系统播报女声 | Accessibility mode has been activated. The game will provide full voice announcements. | 4.97 |
| voice_on_uk.wav | 无障碍开启播报 | 英式 | 中性系统播报女声 | 同上 | 5.42 |
| voice_off_us.wav | 无障碍关闭播报 | 美式 | 中性系统播报女声 | Accessibility mode has been deactivated. If you want to turn it on again, please double-tap with one finger. | 7.24 |
| voice_off_uk.wav | 无障碍关闭播报 | 英式 | 中性系统播报女声 | 同上 | 7.45 |

## 二、背景音乐（2 条，目录 `res/raw/`，m4a）

- **生成工具**：text_to_music（原创氛围乐，无歌词、无人声）

| 文件名 | 用途 | prompt 要点 |
|---|---|---|
| bgm_menu.m4a | 菜单 / 基地氛围 | 克制的科幻电子氛围乐，平缓铺底，不含旋律人声 |
| bgm_battle.m4a | 战斗推演 | 紧张推进的科幻战斗配乐，节奏上扬，无歌词 |

> 备注：`bgm_menu.m4a` 首次生成被歌曲相似度版权校验拦截，已按原创氛围乐指令重新生成并通过；版权校验覆盖歌词与旋律相似度。

## 三、环境音（2 条 WAV，可循环）

- **生成工具**：text_to_audio_plus
- **时长**：12.00 秒 / 条，循环播放

| 文件名 | 用途 | prompt 要点 |
|---|---|---|
| amb_station.wav | 空间站环境 | 低频设备嗡鸣、轻微机械运转声，安静底噪 |
| amb_battle.wav | 战场环境 | 远处炮火闷响、能量场低鸣，压抑循环底噪 |

## 四、战斗 / 动作音效（6 条 WAV）

- **生成工具**：text_to_audio_plus
- 全部为纯科幻热兵器 / 能量质感，无人声、无歌词；未使用刀剑拳脚等冷兵器声音。

| 文件名 | 用途 | prompt 要点 | 时长(秒) |
|---|---|---|---|
| sfx_shot.wav | 热兵器射击 | 磁轨 / 等离子炮射击感，短促锐响 | 0.96 |
| sfx_explode.wav | 爆破命中 | 能量爆破命中闷响与碎裂感 | 1.38 |
| sfx_shield.wav | 护盾展开 | 能量屏障展开的低频嗡鸣与渐强声 | 1.48 |
| sfx_card_draw.wav | 抽牌声 | 卡牌抽起的轻脆摩擦 / 闪动声 | 0.55 |
| sfx_hit.wav | 装甲受击 | 装甲表面撞击闷响 | 0.93 |
| sfx_armor.wav | 装甲格挡 | 厚重装甲格挡的金属钝响 | 0.79 |

## 五、素材重新放置方式

若要在本地构建包内附带素材：将对应文件放入 `res/raw/`，保持上表文件名；
代码按资源名加载，无需改动源码。未放入素材的条目会在运行时静默跳过并回落 TTS。

## 六、版权声明

- 本仓库源码以 MIT 协议发布（见 `LICENSE`）。
- 上述配音、音乐、音效与环境音的权利归各自生成来源 / 权利方所有；
  二次分发、商用或公开播放需另行取得相应授权。
