local function setup(player)
  set_team(player, "template_magic")
  set_mana(player, 100, 100)
  grant_xp(player, 250)
  unlock_skill(player, "template.magic_shot")
  equip_skill(player, "primary", "template.magic_shot")
  equip_weapon(player, "mainhand", "template.arcane_focus")
  send_message("Template Magic Shot ready. Press Z to fire.", player)
end

local function launch(player)
  play_sound(player, "minecraft:entity.evoker.cast_spell", "player")
  launch_projectile(player, "minecraft:armor_stand", "template_mod_magic_shot:arcane_bolt", "spin", "flash", 1.55, 8, 1.1, 40, 0.95, "template_magic_shot", true, 0.2, 1, 1.5)
end

function on_server_start(ctx) log_info("Template Mod Magic Shot loaded") end
function on_reload(ctx) log_info("Template Mod Magic Shot reloaded") end
function on_player_join(ctx) setup(ctx.player) end

function on_skill_key(ctx)
  if ctx.skill == "template.magic_shot" or ctx.skill == "light" then launch(ctx.player) end
end

function on_chat(ctx)
  if ctx.message == "!magic_shot_setup" or ctx.message == "!setup" then setup(ctx.player) end
end
