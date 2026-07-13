# Template Mod Magic Shot

เทมเพลตนี้เป็นม็อดตัวอย่างแบบยิงพลังสำหรับ `Shyne Core 2.1.0`

มีให้ครบ:
- `mod.json`
- `main.lua`
- `skills/magic_shot.json`
- `weapons/arcane_focus.json`
- `bbmodels/arcane_bolt.bbmodel`
- `textures/arcane_bolt.png`

## วิธีใช้

1. คัดลอกโฟลเดอร์นี้ไปไว้ใน `shyne-mods/template_mod_magic_shot`
2. เข้าเกม
3. ใช้ `/shyne reload`

## การควบคุม

- `Z` = ยิง `template.magic_shot`

## แชตทดสอบ

- `!magic_shot_setup`
  ใช้ setup skill/weapon ให้ตัวเองอีกครั้ง

## จุดที่แก้ต่อได้ง่าย

- แก้แรงยิงใน `main.lua`
- แก้ mana/cooldown ใน `skills/magic_shot.json`
- เปลี่ยนไอเท็มอาวุธใน `weapons/arcane_focus.json`
