function on_server_start(args)
  log_info("lua magic mod loaded")
  load_bbmodel("shyne-mods/example_lua_magic/bbmodels/aura_ring.bbmodel")
end

function on_chat(args)
  local player = args.player
  local message = args.message

  if message == "!luaaura" then
    attach_model(player, "example_lua_magic:aura_ring", 0.0, 1.0, 0.0, 1.5, "")
    play_animation(player, "example_lua_magic:aura_ring", "pulse")
    play_sound(player, "minecraft:block.beacon.power_select", "master")
    send_message("Lua aura activated", player)
  elseif message == "!luabolt" then
    launch_projectile(player, "minecraft:armor_stand", "example_lua_magic:aura_ring", "pulse", "", 1.0, 6.0, 1.0, 40, 1.0, "lua_bolt", true, 0.15, 0, 0.0)
  elseif message == "!luaoff" then
    stop_animation(player)
    detach_model(player)
    send_message("Lua aura removed", player)
  end
end
