function on_server_start(ctx)
  load_bbmodel("shyne-mods/example_magic/bbmodels/aura_ring.bbmodel")
end

function on_player_join(ctx)
  set_team(ctx.player, "blue")
  set_mana(ctx.player, 100, 100)
  send_message("Use Z/X/C/V for magic skills; !familiar, !shield, !bolt, !magic_off", ctx.player)
end

function on_chat(ctx)
  if ctx.message == "!familiar" then
    summon_entity(ctx.player, "minecraft:armor_stand", "example_magic:aura_ring", "pulse", 400, 0, 1.3, 0, 1.2, "familiar_blue")
  elseif ctx.message == "!shield" then
    summon_entity(ctx.player, "minecraft:armor_stand", "example_magic:aura_ring", "pulse", 220, 0, 1.1, 0, 1.7, "shield_drone")
  elseif ctx.message == "!bolt" then
    launch_projectile(ctx.player, "minecraft:armor_stand", "example_magic:aura_ring", "pulse", "pulse", 1.2, 6, 1, 50, 1, "arcane_bolt", true, 0.22, 1, 2)
  elseif ctx.message == "!magic_off" then
    despawn_owner_summons(ctx.player)
    stop_animation(ctx.player)
    reset_combo(ctx.player)
  end
end

function on_skill_key(ctx)
  if ctx.skill == "light" or ctx.skill == "heavy" or ctx.skill == "finisher" then
    advance_combo(ctx.player, "arcane_combo", ctx.skill, 3, 30, "example_magic:aura_ring", "combo_")
  elseif ctx.skill == "utility" then
    summon_entity(ctx.player, "minecraft:armor_stand", "example_magic:aura_ring", "pulse", 160, 0, 1.1, 0, 1.7, "shield_drone")
  end
end
