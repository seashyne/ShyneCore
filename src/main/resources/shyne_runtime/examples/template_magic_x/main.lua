local function launch(player)
  play_sound(player, "minecraft:entity.evoker.cast_spell", "player")
  launch_projectile(player, "minecraft:armor_stand", "template_magic_x:arcane_bolt", "spin", "flash", 1.55, 8, 1.1, 40, 0.95, "arcane_bolt", true, 0.2, 1, 1.5)
end

function on_server_start(ctx)
  load_bbmodel("shyne-mods/template_magic_x/bbmodels/arcane_bolt.bbmodel")
  log_info("Template Magic X loaded")
end

function on_player_join(ctx)
  set_team(ctx.player, "mage_blue")
  set_mana(ctx.player, 100, 100)
  send_message("Template Magic X: press X to fire.", ctx.player)
end

function on_skill_key(ctx)
  if ctx.skill == "heavy" then launch(ctx.player) end
end

function on_chat(ctx)
  if ctx.message == "!xbolt" then launch(ctx.player) end
end
