models {
  "shyne-mods/example_lua_easy_magic/bbmodels/aura_ring.bbmodel"
}

skill("arc_bolt", {
  cast = projectile.skill {
    model = "example_lua_easy_magic:aura_ring",
    animation = "pulse",
    damage = 6,
    speed = 1.15,
    homing = true,
    homing_strength = 0.12,
    tag = "easy_bolt"
  }
})

commands {
  ["!aura"] = function(ctx)
    aura("example_lua_easy_magic:aura_ring", {
      entity = ctx.player,
      animation = "pulse",
      y = 1.0,
      scale = 1.5,
      sound = "minecraft:block.beacon.power_select"
    })
    say("Easy Lua aura activated", ctx.player)
  end,

  ["!bolt"] = "arc_bolt",

  ["!familiar"] = presets.familiar {
    model = "example_lua_easy_magic:aura_ring",
    animation = "pulse",
    tag = "shield_drone",
    y = 1.2,
    scale = 1.7,
    duration = 160
  },

  ["!off"] = function(ctx)
    unaura(ctx.player)
    familiar.clear(ctx.player)
    say("Effects removed", ctx.player)
  end
}

keys {
  light = "arc_bolt",
  utility = function(ctx)
    aura("example_lua_easy_magic:aura_ring", {
      entity = ctx.player,
      animation = "pulse",
      y = 1.0,
      scale = 1.3
    })
  end
}

on("player_join", function(ctx)
  player.say("Lua easy layer ready. Try !aura, !bolt, !familiar, !off", ctx)
end)
