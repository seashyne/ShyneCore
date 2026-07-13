vanilla_model.PLAYER:visible(false)
vanilla_model.HAT:visible(false)
vanilla_model.LEFT_ARM:visible(false)
vanilla_model.RIGHT_ARM:visible(false)
sync.allow_var("glow")
sync.allow_var("trail_color")
sync.allow_var("profile")
sync.local_only_part("model.root.Aura", true)

emotes.register("tail_spin", {
  animation = "pulse",
  title = "Tail Spin",
  description = "Play the pulse animation and spin the tail locally.",
  page = "emotes",
  local_only = true
})

emotes.bind("join_world", "tail_spin")

local social = action_wheel:newPage("social")
social:newAction():id("glow_on"):title("Glow On"):description("Broadcast glow = on to remote viewers."):onLeftClick(function()
  state.synced("glow", true)
  state.synced("trail_color", {0.2, 0.6, 1.0})
end)
social:newAction():id("glow_off"):title("Glow Off"):description("Turn the synced glow trail off."):onLeftClick(function()
  state.synced("glow", false)
end)
social:newAction():id("mood_happy"):title("Mood Happy"):description("Send a happy profile snapshot to remote players."):onLeftClick(function()
  state.synced("profile", { mood = "happy", wave = true, tail = vectors.vec3(0, 1.5, 0) })
end)

action_wheel:setPage(social)

action_wheel:newAction()
  :id("local_tail_spin")
  :title("Tail Spin")
  :description("Trigger the local emote graph.")
  :localOnly(true)
  :onLeftClick(function()
    state.synced("spin", true)
    emotes.trigger("join_world")
  end)

function events.ENTITY_INIT()
  anim.play("pulse")
  emotes.trigger("join_world")
end

function events.TICK()
  local t = (state.get("t") or 0) + 1
  state.set("t", t)
  local profile = state.synced("profile") or {}
  local tail = profile.tail or vectors.vec3(0, 0, 0)
  local angle = math.sin(t / 8) * 14
  models.model.root.Tail:rot(angle, state.synced("spin") and (t * 8) or 0, 0)
  models.model.root.Tail.tip:pos(tail.x or 0, tail.y or 0, tail.z or 0)
end
