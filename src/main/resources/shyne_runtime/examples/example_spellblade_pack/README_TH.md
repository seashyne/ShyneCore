# Example Spellblade Pack

ตัวอย่างนี้เป็น Lua pack แบบพร้อมใช้สำหรับ `Shyne Core 2.7.0 / Minecraft 26.1.2`

มีครบ:
- `mod.json`
- `main.lua`
- `skills/*.json`
- `weapons/*.json`
- `bbmodels/arcane_bolt.bbmodel`
- `textures/arcane_bolt.png`

## วิธีใช้

1. คัดลอกโฟลเดอร์นี้ไปไว้ใน `shyne-mods/example_spellblade_pack`
2. เข้าเกม
3. รัน `/shyne reload`

## ปุ่มที่ใช้

- `Z` = `sea.arc`
- `X` = `sea.riptide`
- `C` = `sea.guard`
- `V` = `sea.void_finish`

## แชตทดสอบ

- `!spellblade_setup` : ใส่ setup ให้ตัวเองอีกครั้ง

## จุดสำคัญ

- ตัวอย่างนี้ map ปุ่ม `Z/X/C/V` ไปยัง `primary/secondary/utility/ultimate`
- ถ้า equip skill ไว้แล้ว `on_skill_key` จะได้รับ `skill_id` จริง ไม่ใช่แค่ `light/heavy/utility/finisher`
