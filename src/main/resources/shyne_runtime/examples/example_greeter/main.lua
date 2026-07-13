local join_count = 0

function on_server_start(ctx)
  log_info("Example Greeter Lua pack started")
  broadcast("§6[Greeter] §fServer is ready. Lua packs are active!")
end

function on_player_join(ctx)
  join_count = join_count + 1
  send_message("§aยินดีต้อนรับ " .. ctx.player .. "!", ctx.player)
  send_message("§7คุณเป็นผู้เล่นคนที่ §e" .. join_count, ctx.player)
  broadcast("§e" .. ctx.player .. " §fได้เข้าร่วมเซิร์ฟเวอร์!")
  give_item(ctx.player, "minecraft:bread", 8)
  give_item(ctx.player, "minecraft:torch", 16)
  play_sound(ctx.player, "minecraft:entity.player.levelup", "master")
end

function on_player_leave(ctx)
  broadcast("§c" .. ctx.player .. " §fได้ออกจากเซิร์ฟเวอร์")
end

function on_chat(ctx)
  if ctx.message == "!help" then
    send_message("§6[Greeter] §f!help, !give, !time", ctx.player)
  elseif ctx.message == "!give" then
    give_item(ctx.player, "minecraft:diamond", 1)
  elseif ctx.message == "!time" then
    run_command("time query daytime")
  end
end

function on_tick(ctx)
  if ctx.tick % 6000 == 0 then broadcast("§7[Greeter] §fพิมพ์ §e!help") end
end
