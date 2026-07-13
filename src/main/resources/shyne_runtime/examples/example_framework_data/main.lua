function on_server_start(ctx)
  load_bbmodel("shyne-mods/example_magic/bbmodels/aura_ring.bbmodel")
end

function on_player_join(ctx)
  local name = ctx.player
  grant_xp(name, 250)
  unlock_skill(name, "mage.arc_bolt")
  equip_skill(name, "primary", "mage.arc_bolt")
  equip_weapon(name, "mainhand", "mage.training_staff")
  send_message("Framework data example loaded: profile + skill + weapon synced.", name)
end

function on_skill_key(ctx)
  if ctx.skill == "mage.arc_bolt" then
    play_animation(ctx.player, "example_magic:aura_ring", "pulse")
  end
end
