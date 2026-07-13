# Template Magic X

ตัวอย่าง Lua content pack สำหรับ `Shyne Core` ที่ทำให้กด `X` แล้วปล่อยพลังเวทออกไป

## ใช้ยังไง

1. คัดลอกโฟลเดอร์นี้ไปไว้ใน `shyne-mods/template_magic_x`
2. เข้าเกมด้วย `Shyne Core`
3. กด `X`

## ทำไมต้อง X

ค่าเริ่มต้นของ `Shyne Core` คือ:
- `Z` = `light`
- `X` = `heavy`
- `C` = `utility`
- `V` = `finisher`

ดังนั้น template นี้จะจับ hook `on_skill_key` แล้วเช็กว่า `skill == "heavy"`

## ไฟล์สำคัญ

- `mod.json` : metadata ของ content pack
- `main.lua` : logic หลัก
- `bbmodels/arcane_bolt.bbmodel` : โมเดลพลังเวท
- `textures/arcane_bolt.png` : texture เริ่มต้น

## ถ้าจะเปลี่ยนชื่อโฟลเดอร์

ถ้าคุณเปลี่ยนชื่อโฟลเดอร์ template นี้ ต้องแก้ path ใน `main.lua` บรรทัด `load_bbmodel(...)` ให้ตรงด้วย

## จุดที่แก้ต่อยอดได้ง่าย

- ความแรงเวท: ค่า `damage`
- ความเร็วเวท: ค่า `speed`
- ลูกตามเป้า: `homing` และ `homing_strength`
- ระเบิดเป็นวง: `explode_radius`
- โมเดล/สีพลังเวท: แก้ใน `bbmodel` และ `texture`
