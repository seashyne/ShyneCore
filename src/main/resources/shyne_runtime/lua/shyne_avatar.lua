avatar = {}
function avatar.id() return AVATAR_ID end
function avatar.path() return AVATAR_PATH end

state = {}
function state.get(key) return _avatar_state_get(key) end
function state.set(key, value) _avatar_state_set(key, value) end
function state.synced(key, value)
  if value ~= nil then _avatar_synced_set(key, value) end
  return _avatar_synced_get(key)
end
function state.synced_get(player_id, key)
  return _avatar_remote_synced_get(player_id, key)
end
function state.vec3(x, y, z) return { x = x or 0, y = y or 0, z = z or 0 } end
function state.table(value) return value or {} end

local function part_proxy(path)
  local t = { _path = path }
  local mt = {
    __index = function(_, key)
      if key == "visible" then return function(_, value) _avatar_part_mutate(path, "visible", value) return t end end
      if key == "show" then return function() _avatar_part_mutate(path, "visible", true) return t end end
      if key == "hide" then return function() _avatar_part_mutate(path, "visible", false) return t end end
      if key == "rot" then return function(_, x, y, z) _avatar_part_mutate(path, "rot", x or 0, y or 0, z or 0) return t end end
      if key == "pos" then return function(_, x, y, z) _avatar_part_mutate(path, "pos", x or 0, y or 0, z or 0) return t end end
      if key == "scale" then return function(_, x, y, z) _avatar_part_mutate(path, "scale", x or 1, y or 1, z or 1) return t end end
      if key == "reset" then return function() _avatar_part_mutate(path, "reset") return t end end
      return part_proxy(path .. "." .. tostring(key))
    end
  }
  return setmetatable(t, mt)
end

models = { model = part_proxy("model") }
function models.part(path) return part_proxy(path) end

vanilla_model = setmetatable({}, {
  __index = function(_, key)
    local proxy = {}
    function proxy:visible(value)
      _avatar_vanilla_visible(tostring(key), value)
      return proxy
    end
    return proxy
  end
})

anim = {}
function anim.play(name) _avatar_anim_play(name) end
function anim.stop(name) _avatar_anim_stop(name) end

emotes = {}
function emotes.register(id, opts)
  opts = opts or {}
  _avatar_emote_register(
    id,
    opts.animation or id,
    opts.title or id,
    opts.description or "",
    opts.page or "emotes",
    opts.loop and true or false,
    opts.local_only and true or false,
    opts.close_on_use == nil and true or (opts.close_on_use and true or false)
  )
end
function emotes.play(id) return _avatar_emote_play(id) end
function emotes.bind(trigger, emote_id) _avatar_graph_bind(trigger, emote_id) end
function emotes.trigger(trigger) return _avatar_graph_trigger(trigger) end

vectors = {}
function vectors.vec3(x, y, z) return { x = x or 0, y = y or 0, z = z or 0 } end

action_wheel = { _actions = {}, _page = "main" }
function action_wheel:newPage(id)
  local page = { _id = id or ("page_" .. tostring(math.random(1000000))), _actions = {} }
  function page:newAction()
    local action = { _id = "action_" .. tostring(math.random(1000000)), _title = "Action", _description = "", _local_only = false, _close_on_use = true }
    function action:id(v) self._id = v return self end
    function action:title(v) self._title = v return self end
    function action:description(v) self._description = v return self end
    function action:localOnly(v) self._local_only = v and true or false return self end
    function action:closeOnUse(v) self._close_on_use = v == nil and true or (v and true or false) return self end
    function action:onLeftClick(fn) _avatar_action_add(self._id, self._title, self._description, page._id, self._local_only, self._close_on_use, fn) return self end
    return action
  end
  return page
end
function action_wheel:setPage(page) self._page = page and page._id or "main" end
function action_wheel:newAction()
  local action = { _id = "action_" .. tostring(math.random(1000000)), _title = "Action", _description = "", _local_only = false, _close_on_use = true }
  function action:id(v) self._id = v return self end
  function action:title(v) self._title = v return self end
  function action:description(v) self._description = v return self end
  function action:localOnly(v) self._local_only = v and true or false return self end
  function action:closeOnUse(v) self._close_on_use = v == nil and true or (v and true or false) return self end
  function action:onLeftClick(fn) _avatar_action_add(self._id, self._title, self._description, action_wheel._page, self._local_only, self._close_on_use, fn) return self end
  return action
end

events = events or {}


camera = {}
function camera.local_only(value) _avatar_camera_set("local_only", value and true or false) end
function camera.first_person_masking(value) _avatar_camera_set("first_person_masking", value and true or false) end
function camera.hide_head_in_first_person(value) _avatar_camera_set("hide_head_in_first_person", value and true or false) end

textures = {}
function textures.sync(mode) _avatar_texture_sync(mode or "manifest") end

sync = {}
function sync.remote_snapshot(value) _avatar_sync_policy("remote_snapshot", "", value and true or false) end
function sync.remote_vars(value) _avatar_sync_policy("remote_vars", "", value and true or false) end
function sync.allow_var(key) _avatar_sync_policy("allow_var", key or "", true) end
function sync.local_only_part(path, value) _avatar_sync_policy("local_only_part", path or "", value == nil and true or (value and true or false)) end
function sync.local_only_vanilla(part, value) _avatar_sync_policy("local_only_vanilla", part or "", value == nil and true or (value and true or false)) end

function state.schema(path) _avatar_schema_set(path or "") end
function state.validate(key, value) return _avatar_schema_validate(key, value) end

shyne_mod = shyne_mod or {}
function shyne_mod.id() return avatar.id() end
function shyne_mod.path() return avatar.path() end
