local function setup(player)
  set_team(player, "spellblade_blue")
  set_mana(player, 120, 120)
  grant_xp(player, 600)
  unlock_skill(player, "sea.arc")
  unlock_skill(player, "sea.riptide")
  unlock_skill(player, "sea.guard")
  unlock_skill(player, "sea.void_finish")
  equip_skill(player, "primary", "sea.arc")
  equip_skill(player, "secondary", "sea.riptide")
  equip_skill(player, "utility", "sea.guard")
  equip_skill(player, "ultimate", "sea.void_finish")
  equip_weapon(player, "mainhand", "sea.tide_focus")
end

function on_server_start(ctx)
  load_bbmodel("shyne-mods/example_spellblade_pack/bbmodels/arcane_bolt.bbmodel")
  log_info("Example Spellblade Lua pack ready")
end

function on_reload(ctx) log_info("Example Spellblade Lua pack reloaded") end

function on_player_join(ctx)
  setup(ctx.player)
  send_message("Z = Sea Arc, X = Riptide, C = Guard, V = Void Finish", ctx.player)
end

function on_skill_key(ctx)
  if ctx.skill == "sea.arc" then
    play_sound(ctx.player, "minecraft:entity.evoker.cast_spell", "player")
    launch_projectile(ctx.player, "minecraft:armor_stand", "example_spellblade_pack:arcane_bolt", "spin", "flash", 1.35, 7, 1, 34, 0.9, "sea_arc", true, 0.18, 0, 0)
  elseif ctx.skill == "sea.riptide" then
    play_sound(ctx.player, "minecraft:item.trident.throw", "player")
    launch_projectile(ctx.player, "minecraft:armor_stand", "example_spellblade_pack:arcane_bolt", "spin", "flash", 1.85, 10, 1.2, 28, 1.05, "sea_riptide", true, 0.24, 1, 1.5)
  elseif ctx.skill == "sea.guard" then
    play_sound(ctx.player, "minecraft:item.shield.block", "player")
    summon_entity(ctx.player, "minecraft:armor_stand", "example_spellblade_pack:arcane_bolt", "flash", 120, 0, 1, 0, 1.25, "tide_guard")
  elseif ctx.skill == "sea.void_finish" then
    play_sound(ctx.player, "minecraft:entity.ender_dragon.growl", "player")
    advance_combo(ctx.player, "sea_combo", "finisher", 3, 50, "example_spellblade_pack:arcane_bolt", "combo_")
    launch_projectile(ctx.player, "minecraft:armor_stand", "example_spellblade_pack:arcane_bolt", "spin", "flash", 2.1, 14, 1.4, 26, 1.2, "sea_void_finish", true, 0.28, 2, 2.5)
  end
end

function on_chat(ctx)
  if ctx.message == "!spellblade_setup" then
    setup(ctx.player)
    send_message("Spellblade setup applied again.", ctx.player)
  end
end
