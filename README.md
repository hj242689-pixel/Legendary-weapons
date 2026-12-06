# Mythic Arms (Minecraft 1.20.1, Forge 47.x)

## JAR कैसे बनाएँ

### तरीका A: GitHub (PC पर कुछ install नहीं करना)
1. github.com पर नया repository बनाएँ।
2. इस folder के अंदर की सारी चीज़ें upload करें (`.github` folder भी, यह छुपा हुआ हो सकता है)।
3. **Actions** tab खोलें, "Build mod" के पूरा होने का इंतज़ार करें।
4. उस run के नीचे **mythicarms-jar** download करें, unzip करें, jar को `mods` folder में डालें।

अगर `.github` upload न हो: Add file > Create new file, नाम `.github/workflows/build.yml` लिखें और फ़ाइल का text paste करें।

### तरीका B: अपने PC पर
JDK 17 और Gradle 8.8 install करें, इस folder में `gradle build` चलाएँ। jar `build/libs` में मिलेगा।

## Controls

| वेपन | Damage | पावर |
|---|---|---|
| Surtr's Forge | 9 hearts | Jump करें, हवा में SHIFT दबाएँ: ज़मीन के ब्लॉक लहर की तरह उठते हैं |
| | | X को 3 सेकंड hold करें: 5 सेकंड का घूमता हमला, ब्लॉक टूटते हैं |
| Dread Knight's Scythe | 6 hearts | हर वार पर 2 hearts heal और target को blindness |
| | | Right click 1 सेकंड hold करके छोड़ें: Reaper Slash (mob one shot) + fangs |
| | | X: चारों तरफ़ evoker fangs |
| Dark Queen's Staff | | Right click: Warden sonic beam (10 hearts) |
| | | X: आपका Warden, लगभग 1 मिनट के लिए |

Cooldown: Slam 4s, Whirlwind 10s, Reaper Slash 10s, Fangs 8s, Beam 3s, Warden 2 मिनट।
X बटन Options > Controls > Mythic Arms में बदल सकते हैं (Creative में X "Load Toolbar" भी है)।

## Crafting
- Hammer: ऊपर netherite, magma block, netherite; बीच और नीचे blaze rod (बीच की column)
- Scythe: ऊपर netherite, netherite, totem of undying; बीच और नीचे bone
- Staff: ऊपर echo shard, बीच nether star, नीचे end rod

Creative inventory में तीनों **Combat** tab में हैं।

## Models
Weapon models और textures आपके दिए हुए packs से हैं। Mod को public करने से पहले उनके creators की शर्तें देख लें।

## नया: बॉस, मटेरियल, Mythic Weapon Crafter

**Mythic Weapon Crafter** (5x5 table) पर तीनों वेपन बनते हैं। Crafter ख़ुद Creative में मिलता है (Mythic Arms tab)।
- Hammer: `C N K N C` / बीच में `R`, नीचे `R` (C=Crisminium, N=Netherite Scrap, K=Wither Skull, R=Metallinium Rod)
- Scythe: `S S K S S` / `W` / `T` (S=Steel Ingot, K=Skull, W=Night Watcher Rod, T=Stick)
- Staff: `M D M` / `U` / `U` (M=Metallinium, D=Diamond, U=Sculk)
- Metallinium Rod: सामान्य crafting table में 2 Metallinium ऊपर-नीचे, 2 rod मिलते हैं।
(Shape 5x5 में कहीं भी रखी जा सकती है।)

**बॉस** (health 120-150, भारी damage, boss bar, हर एक के एनिमेशन):
- Ancient Guardian: Deep Dark जैसी underground cavern में (y -52 से -24), Metallinium देता है
- Prototype Defender: ज़मीन पर तांबे का महल, Crisminium देता है
- The Keeper: खुला अंधेरा कब्रिस्तान, Night Watcher Rod देता है
हर arena में chest है जिसमें सारे मटेरियल मिलते हैं। हर बॉस steel और 35% चांस पर एक वेपन भी गिराता है।
Arenas world में हर जगह अपने-आप बनते हैं (दुर्लभ हैं)। जल्दी देखने के लिए spawn egg से बॉस बुलाओ।
