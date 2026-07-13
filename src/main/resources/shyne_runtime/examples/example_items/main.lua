local starter = {
  {"minecraft:wooden_sword", 1}, {"minecraft:wooden_pickaxe", 1},
  {"minecraft:bread", 16}, {"minecraft:torch", 32}, {"minecraft:oak_log", 64}
}

local function give_kit(player)
  for _, item in ipairs(starter) do give_item(player, item[1], item[2]) end
  send_message("§aได้รับ Starter Kit แล้ว!", player)
  play_sound(player, "minecraft:entity.item.pickup", "master")
end

function on_player_join(ctx)
  give_kit(ctx.player)
  send_message("§7พิมพ์ §e!kit §7หรือ §e!shop", ctx.player)
end

function on_chat(ctx)
  if ctx.message == "!kit" then
    give_kit(ctx.player)
  elseif ctx.message == "!shop" then
    send_message("§6[Shop] §f!buy diamond, !buy food, !buy arrows", ctx.player)
  elseif ctx.message == "!buy diamond" then
    give_item(ctx.player, "minecraft:diamond", 1)
  elseif ctx.message == "!buy food" then
    give_item(ctx.player, "minecraft:cooked_beef", 32)
  elseif ctx.message == "!buy arrows" then
    give_item(ctx.player, "minecraft:arrow", 64)
  elseif ctx.message == "!heal" then
    run_command("effect give " .. ctx.player .. " minecraft:instant_health 1 10 true")
  end
end
