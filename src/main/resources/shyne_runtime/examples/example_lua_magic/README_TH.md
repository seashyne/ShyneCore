# Example Lua Magic

ตัวอย่างม็อด Lua สำหรับ Shyne Core

- ใช้ `script_engine: "lua"` ใน `mod.json`
- ใช้ `entry: "main.lua"` เพื่อชี้ไฟล์หลัก
- ฟังก์ชัน hook เขียนแบบ `function on_chat(args) ... end`
- action สำคัญเรียกได้โดยตรง เช่น `send_message`, `attach_model`, `play_animation`, `launch_projectile`

คำสั่งทดสอบ:
- `!luaaura`
- `!luabolt`
- `!luaoff`
