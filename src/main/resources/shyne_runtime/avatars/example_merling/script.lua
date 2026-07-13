
vanilla_model.PLAYER:visible(false)

models.model.Tail:visible(true)

state.set("tail_wave", 0)

action_wheel:newAction()
  :title("Toggle Tail")
  :onLeftClick(function()
    local hidden = state.get("tail_hidden") == true
    state.set("tail_hidden", not hidden)
    models.model.Tail:visible(hidden)
  end)

function events.ENTITY_INIT()
  anim.play("idle")
end

function events.TICK()
  local wave = (state.get("tail_wave") or 0) + 1
  state.set("tail_wave", wave)
  local angle = math.sin(wave / 6) * 12
  models.model.Tail:rot(angle, 0, 0)
end
