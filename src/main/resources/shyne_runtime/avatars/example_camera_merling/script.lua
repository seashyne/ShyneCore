vanilla_model.PLAYER:visible(false)
vanilla_model.HEAD:visible(false)
camera.local_only(true)
camera.first_person_masking(true)
camera.hide_head_in_first_person(true)
textures.sync("manifest")
state.schema("synced.schema.json")
sync.remote_snapshot(true)
sync.remote_vars(true)
sync.allow_var("profile")
sync.local_only_vanilla("HEAD", true)
sync.local_only_part("model.root.Head", true)

emotes.register("focus_idle", {
  animation = "idle",
  title = "Focus Idle",
  description = "Return to the calm idle emote.",
  page = "camera"
})
emotes.bind("camera_boot", "focus_idle")

action_wheel:newAction()
  :id("focus_idle")
  :title("Focus Idle")
  :description("Replay the main idle emote.")
  :onLeftClick(function()
    emotes.trigger("camera_boot")
  end)

function events.ENTITY_INIT()
  emotes.trigger("camera_boot")
  state.synced("profile", { mood = "focus", tint = {0.3, 0.8, 1.0}, tail = vectors.vec3(0, 1.2, 0) })
end

function events.TICK()
  local t = (state.get("t") or 0) + 1
  state.set("t", t)
  local profile = state.synced("profile") or {}
  local tail = profile.tail or vectors.vec3(0, 1.2, 0)
  models.model.root.Tail:rot(math.sin(t / 6) * 10, 0, 0)
  models.model.root.Tail.tip:pos(tail.x or 0, tail.y or 0, tail.z or 0)
end
