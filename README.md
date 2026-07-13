# Shyne Core

`Shyne Core` เป็น Fabric framework สำหรับ avatar, Blockbench model, animation, skill, special power, projectile, summon, profile, weapon และ Lua content packs

## Version

- Mod: `2.7.0-alpha-lua-26.1.2`
- Minecraft: `26.1.2`
- Java: `25`
- Script runtime: sandboxed LuaJ (in-process)

Shyne Core ไม่ต้องใช้ Python และไม่เปิด process ภายนอก

## Build

```powershell
.\gradlew.bat clean build
```

JAR จะอยู่ใน `build/libs` และ task `check` จะตรวจว่า bundled packs เป็น Lua-only

## Lua content pack

สร้างโฟลเดอร์ใน `.minecraft/shyne-mods`:

```text
my_pack/
├─ mod.json
├─ main.lua
├─ skills/
├─ weapons/
├─ bbmodels/
└─ textures/
```

```json
{
  "id": "my_pack",
  "script_engine": "lua",
  "entry": "main.lua"
}
```

Lua runtime ปิด filesystem, OS, Java reflection, module loader และมี instruction limit ต่อ hook ดู API เพิ่มเติมที่ `docs/LUA_EASY_API_TH.md`

## License

ดู `LICENSE`
