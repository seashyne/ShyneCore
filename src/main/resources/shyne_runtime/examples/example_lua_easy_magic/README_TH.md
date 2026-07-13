# Example Lua Easy Magic

ตัวอย่างนี้ใช้ **Lua easy layer** ของ Shyne Core 2.2.0 เพื่อให้เขียนม็อดสั้นลง คล้ายแนว declarative/registry แบบ Figura มากขึ้น

## จุดเด่น
- ใช้ `models { ... }` สำหรับ preload `.bbmodel`
- ใช้ `commands { ... }` สำหรับ map ข้อความแชต → action/skill/function
- ใช้ `keys { ... }` สำหรับ map ปุ่ม skill → action/skill/function
- ใช้ `skill("id", { ... })` สำหรับ define skill แบบง่าย
- ใช้ helper อย่าง `aura(...)`, `projectile.skill { ... }`, `presets.familiar { ... }`

## ลองใช้งาน
- `!aura`
- `!bolt`
- `!familiar`
- `!off`

## รูปแบบที่รองรับ
ค่าใน `commands {}` และ `keys {}` ใส่ได้ 3 แบบ
- string: ใช้เป็น skill id แล้ว `cast(...)` ให้เลย
- function(ctx): เขียน logic เพิ่มเอง
- table/action spec: ใช้ `type = "cast"|"aura"|"projectile"|"summon"|...`
