--[[
  Rasto - Nakama sunucu modülü (Aşama 1: kimlik, profil, gizlilik, hesap silme)

  İstemciye güvenilmez: kullanıcı adı, yaş, cinsiyet, fotoğraf ve gizlilik değerleri
  burada doğrulanır. Hesap metadata'sı sadece sunucu tarafından yazılabilir.

  Hata kodları (gRPC):  3 INVALID_ARGUMENT, 5 NOT_FOUND, 6 ALREADY_EXISTS,
                        7 PERMISSION_DENIED, 9 FAILED_PRECONDITION, 13 INTERNAL
]]

local nk = require("nakama")

local MIN_AGE = 18
local TERMS_VERSION = "2026-12-01"
local AVATAR_MAX_BYTES = 60000

local C_PRIVATE = "rasto_private"   -- gizlilik ayarları (sahibi okuyabilir) ve kimlik bilgileri (sadece sunucu); yazma sadece sunucu
-- NOT: Hesap metadata'sı Nakama'nın kullanıcı/arkadaş API'lerinde diğer oyunculara da döner.
-- Bu yüzden metadata'da sadece herkese açık alanlar tutulur (profile_completed, player_no, gender).
-- Doğum tarihi ve ülke "rasto_private/identity" nesnesinde, sadece sunucunun okuyabileceği şekilde saklanır.
local C_AVATAR = "rasto_avatar"     -- profil fotoğrafı (sadece sunucu okur/yazar, RPC ile sunulur)
local C_STATS = "rasto_stats"       -- istatistikler (sadece sunucu yazar)

local FRIEND_STATE_MUTUAL = 0
local FRIEND_STATE_BLOCKED = 3

local BLOCKED_FRAGMENTS = { "admin", "moderator", "rasto", "support", "destek", "orospu", "yarrak", "fuck", "bitch", "nigger", "siktir" }
local BLOCKED_TOKENS = { amk = true, aq = true, sik = true, pic = true, shit = true, mod = true }

local DEFAULT_PRIVACY = {
  show_online_status = true,
  show_country = true,
  show_stats = "everyone",
  allow_friend_requests = true,
  allow_messages_from = "friends",
}
local VISIBILITY = { everyone = true, friends = true, nobody = true }

---------------------------------------------------------------------------
-- Yardımcılar
---------------------------------------------------------------------------

local function fail(message, code)
  error({ message, code or 3 })
end

local function decode_payload(payload)
  if payload == nil or payload == "" then return {} end
  local ok, data = pcall(nk.json_decode, payload)
  if not ok or type(data) ~= "table" then fail("Geçersiz istek", 3) end
  return data
end

local function require_user(context)
  if context.user_id == nil or context.user_id == "" then fail("Oturum gerekli", 16) end
  return context.user_id
end

local function validate_username(raw)
  if type(raw) ~= "string" then return "Kullanıcı adı gerekli" end
  local name = raw:gsub("^%s+", ""):gsub("%s+$", "")
  if #name < 3 then return "Kullanıcı adı en az 3 karakter olmalı" end
  if #name > 20 then return "Kullanıcı adı en fazla 20 karakter olabilir" end
  if not name:match("^[A-Za-z0-9_%.]+$") then return "Sadece harf, rakam, _ ve . kullanılabilir" end
  if name:sub(1, 1) == "." or name:sub(-1) == "." or name:find("..", 1, true) then
    return "Sadece harf, rakam, _ ve . kullanılabilir"
  end
  local lower = name:lower()
  for _, frag in ipairs(BLOCKED_FRAGMENTS) do
    if lower:find(frag, 1, true) then return "Bu kullanıcı adı kullanılamaz" end
  end
  for token in lower:gmatch("[^_%.]+") do
    if BLOCKED_TOKENS[token] then return "Bu kullanıcı adı kullanılamaz" end
  end
  return nil, name
end

-- Gün sayısı (1970-01-01'den) <-> takvim tarihi. os kütüphanesine bağımlı olmamak için elle hesaplanır.
local function days_from_civil(y, m, d)
  if m <= 2 then y = y - 1 end
  local era = math.floor(y / 400)
  local yoe = y - era * 400
  local mp = (m + 9) % 12
  local doy = math.floor((153 * mp + 2) / 5) + d - 1
  local doe = yoe * 365 + math.floor(yoe / 4) - math.floor(yoe / 100) + doy
  return era * 146097 + doe - 719468
end

local function civil_from_days(z)
  z = z + 719468
  local era = math.floor(z / 146097)
  local doe = z - era * 146097
  local yoe = math.floor((doe - math.floor(doe / 1460) + math.floor(doe / 36524) - math.floor(doe / 146096)) / 365)
  local y = yoe + era * 400
  local doy = doe - (365 * yoe + math.floor(yoe / 4) - math.floor(yoe / 100))
  local mp = math.floor((5 * doy + 2) / 153)
  local d = doy - math.floor((153 * mp + 2) / 5) + 1
  local m = mp < 10 and mp + 3 or mp - 9
  if m <= 2 then y = y + 1 end
  return y, m, d
end

local function parse_date(s)
  if type(s) ~= "string" then return nil end
  local y, m, d = s:match("^(%d%d%d%d)%-(%d%d)%-(%d%d)$")
  if not y then return nil end
  y, m, d = tonumber(y), tonumber(m), tonumber(d)
  if m < 1 or m > 12 or d < 1 or d > 31 then return nil end
  -- Gerçek bir tarih mi? (ör. 31 Şubat reddedilir)
  local cy, cm, cd = civil_from_days(days_from_civil(y, m, d))
  if cy ~= y or cm ~= m or cd ~= d then return nil end
  return y, m, d
end

local function age_today(y, m, d)
  local ty, tm, td = civil_from_days(math.floor(nk.time() / 86400000))
  local age = ty - y
  if tm < m or (tm == m and td < d) then age = age - 1 end
  return age, ty, tm, td
end

local function valid_country(c)
  return type(c) == "string" and c:match("^[A-Z][A-Z]$") ~= nil
end

local function read_object(collection, key, user_id)
  local objects = nk.storage_read({ { collection = collection, key = key, user_id = user_id } })
  if objects and objects[1] then return objects[1].value end
  return nil
end

local function write_object(collection, key, user_id, value, permission_read)
  nk.storage_write({ {
    collection = collection, key = key, user_id = user_id, value = value,
    permission_read = permission_read or 0, permission_write = 0,
  } })
end

local function get_privacy(user_id)
  local p = read_object(C_PRIVATE, "privacy", user_id) or {}
  local out = {}
  for k, v in pairs(DEFAULT_PRIVACY) do
    if p[k] ~= nil then out[k] = p[k] else out[k] = v end
  end
  return out
end

local function friend_ids(user_id, state)
  local ids = {}
  local cursor = nil
  repeat
    local friends, next_cursor = nk.friends_list(user_id, 1000, state, cursor)
    for _, f in ipairs(friends or {}) do ids[f.user.user_id] = true end
    cursor = next_cursor
  until cursor == nil or cursor == ""
  return ids
end

local function count_keys(t)
  local n = 0
  for _ in pairs(t) do n = n + 1 end
  return n
end

local function build_profile(viewer_id, target_id)
  local found, account = pcall(nk.account_get_id, target_id)
  if not found or account == nil or account.user == nil then fail("Oyuncu bulunamadı", 5) end
  local user = account.user
  local meta = user.metadata or {}
  local is_self = viewer_id == target_id

  if not is_self then
    if not meta.profile_completed then fail("Oyuncu bulunamadı", 5) end
    -- Hedef oyuncu bizi engellediyse profil görünmez.
    if friend_ids(target_id, FRIEND_STATE_BLOCKED)[viewer_id] then fail("Oyuncu bulunamadı", 5) end
  end

  local privacy = get_privacy(target_id)
  local identity = read_object(C_PRIVATE, "identity", target_id) or {}
  local friends = friend_ids(target_id, FRIEND_STATE_MUTUAL)
  local stats_raw = read_object(C_STATS, "summary", target_id) or {}
  local stats = {
    games_played = stats_raw.games_played or 0,
    wins = stats_raw.wins or 0,
    losses = stats_raw.losses or 0,
    friend_count = count_keys(friends),
    top_games = stats_raw.top_games or {},
    badges = stats_raw.badges or {},
  }

  local show_stats = is_self
    or privacy.show_stats == "everyone"
    or (privacy.show_stats == "friends" and friends[viewer_id] == true)

  local avatar = read_object(C_AVATAR, "current", target_id)

  local profile = {
    user_id = target_id,
    player_no = meta.player_no,
    username = user.username,
    gender = meta.gender,
    profile_completed = meta.profile_completed == true,
    avatar_data = avatar and avatar.data or nil,
    is_self = is_self,
  }
  if is_self or privacy.show_country then profile.country = identity.country end
  if is_self or privacy.show_online_status then profile.online = user.online == true end
  if show_stats then profile.stats = stats end
  if is_self then profile.privacy = privacy end
  return profile
end

local function next_player_no()
  nk.sql_exec("CREATE SEQUENCE IF NOT EXISTS rasto_player_no START WITH 100001", {})
  local rows = nk.sql_query("SELECT nextval('rasto_player_no') AS n", {})
  return tonumber(rows[1].n)
end

local function set_username(user_id, metadata, username)
  local ok, err = pcall(nk.account_update_id, user_id, metadata, username, nil, nil, nil, nil, nil)
  if not ok then
    local msg = tostring(err)
    if msg:lower():find("username") then fail("Bu kullanıcı adı alınmış", 6) end
    nk.logger_error("account_update_id: " .. msg)
    fail("Profil kaydedilemedi", 13)
  end
end

---------------------------------------------------------------------------
-- RPC'ler
---------------------------------------------------------------------------

local function rpc_get_profile(context, payload)
  local viewer = require_user(context)
  local req = decode_payload(payload)
  local target = req.user_id
  if target == nil or target == "" then target = viewer end
  if type(target) ~= "string" then fail("Geçersiz oyuncu", 3) end
  return nk.json_encode(build_profile(viewer, target))
end

local function rpc_complete_profile(context, payload)
  local user_id = require_user(context)
  local req = decode_payload(payload)
  local account = nk.account_get_id(user_id)
  local meta = account.user.metadata or {}
  if meta.profile_completed then fail("Profil zaten oluşturulmuş", 9) end

  local uerr, username = validate_username(req.username)
  if uerr then fail(uerr, 3) end
  if req.gender ~= "male" and req.gender ~= "female" then fail("Geçersiz cinsiyet", 3) end
  local y, m, d = parse_date(req.birth_date)
  if not y then fail("Geçersiz doğum tarihi", 3) end
  local age = age_today(y, m, d)
  if age < 0 or age > 120 then fail("Geçersiz doğum tarihi", 3) end
  if age < MIN_AGE then fail("Rasto'yu kullanmak için en az " .. MIN_AGE .. " yaşında olmalısın", 9) end
  if not valid_country(req.country) then fail("Geçersiz ülke", 3) end
  if req.terms_version ~= TERMS_VERSION then fail("Kullanım koşullarının güncel sürümü onaylanmalı", 9) end

  -- Önce kullanıcı adını ayarla (alınmışsa burada hata verir ve hiçbir şey yazılmaz).
  meta.player_no = meta.player_no or next_player_no()
  meta.gender = req.gender
  set_username(user_id, meta, username)

  write_object(C_PRIVATE, "identity", user_id, {
    birth_date = string.format("%04d-%02d-%02d", y, m, d),
    country = req.country,
    terms_version = TERMS_VERSION,
    terms_accepted_at = nk.time(),
  }, 0)
  write_object(C_PRIVATE, "privacy", user_id, DEFAULT_PRIVACY, 1)

  meta.profile_completed = true
  set_username(user_id, meta, nil)
  return nk.json_encode(build_profile(user_id, user_id))
end

local function rpc_update_profile(context, payload)
  local user_id = require_user(context)
  local req = decode_payload(payload)
  local account = nk.account_get_id(user_id)
  local meta = account.user.metadata or {}
  if not meta.profile_completed then fail("Önce profil oluşturulmalı", 9) end

  local new_username = nil
  if req.username ~= nil then
    local uerr, name = validate_username(req.username)
    if uerr then fail(uerr, 3) end
    if name ~= account.user.username then new_username = name end
  end
  if req.country ~= nil then
    if not valid_country(req.country) then fail("Geçersiz ülke", 3) end
    local identity = read_object(C_PRIVATE, "identity", user_id) or {}
    identity.country = req.country
    write_object(C_PRIVATE, "identity", user_id, identity, 0)
  end
  if new_username ~= nil then set_username(user_id, meta, new_username) end
  return nk.json_encode(build_profile(user_id, user_id))
end

local function rpc_set_avatar(context, payload)
  local user_id = require_user(context)
  local req = decode_payload(payload)
  if req.remove == true then
    nk.storage_delete({ { collection = C_AVATAR, key = "current", user_id = user_id } })
    return nk.json_encode(build_profile(user_id, user_id))
  end
  if type(req.data) ~= "string" or #req.data == 0 then fail("Fotoğraf gerekli", 3) end
  if #req.data > math.ceil(AVATAR_MAX_BYTES * 4 / 3) + 4 then fail("Fotoğraf çok büyük", 3) end
  local ok, bytes = pcall(nk.base64_decode, req.data)
  if not ok or type(bytes) ~= "string" then fail("Fotoğraf okunamadı", 3) end
  if #bytes > AVATAR_MAX_BYTES then fail("Fotoğraf çok büyük", 3) end
  local b1, b2, b3 = bytes:byte(1, 3)
  if not (b1 == 0xFF and b2 == 0xD8 and b3 == 0xFF) then fail("Sadece JPEG fotoğraf kabul edilir", 3) end
  write_object(C_AVATAR, "current", user_id, { data = req.data, updated_at = nk.time() }, 0)
  return nk.json_encode(build_profile(user_id, user_id))
end

local function rpc_update_privacy(context, payload)
  local user_id = require_user(context)
  local req = decode_payload(payload)
  local p = get_privacy(user_id)
  for _, k in ipairs({ "show_online_status", "show_country", "allow_friend_requests" }) do
    if req[k] ~= nil then
      if type(req[k]) ~= "boolean" then fail("Geçersiz ayar: " .. k, 3) end
      p[k] = req[k]
    end
  end
  for _, k in ipairs({ "show_stats", "allow_messages_from" }) do
    if req[k] ~= nil then
      if not VISIBILITY[req[k]] then fail("Geçersiz ayar: " .. k, 3) end
      p[k] = req[k]
    end
  end
  write_object(C_PRIVATE, "privacy", user_id, p, 1)
  return nk.json_encode(build_profile(user_id, user_id))
end

local function rpc_delete_account(context, payload)
  local user_id = require_user(context)
  -- Hesap ve ona bağlı depolama nesneleri, arkadaşlıklar, oturumlar silinir.
  nk.account_delete_id(user_id, false)
  return "{}"
end

nk.register_rpc(rpc_get_profile, "rasto_get_profile")
nk.register_rpc(rpc_complete_profile, "rasto_complete_profile")
nk.register_rpc(rpc_update_profile, "rasto_update_profile")
nk.register_rpc(rpc_set_avatar, "rasto_set_avatar")
nk.register_rpc(rpc_update_privacy, "rasto_update_privacy")
nk.register_rpc(rpc_delete_account, "rasto_delete_account")

---------------------------------------------------------------------------
-- Hook'lar: filtreyi atlatan istemci isteklerini kapat
---------------------------------------------------------------------------

-- Hesap güncellemesi sadece doğrulamalı RPC'lerden yapılır.
nk.register_req_before(function(context, payload)
  error({ "Profil sadece uygulama üzerinden güncellenebilir", 7 })
end, "UpdateAccount")

-- Google ile kayıtta istemcinin gönderdiği kullanıcı adı yok sayılır;
-- gerçek kullanıcı adı rasto_complete_profile'da filtreden geçerek atanır.
nk.register_req_before(function(context, payload)
  payload.username = nil
  return payload
end, "AuthenticateGoogle")

-- Cihaz girişi yalnızca otomatik testlerde açılır (CI: --runtime.env RASTO_TEST_MODE=1). Üretimde kapalı.
nk.register_req_before(function(context, payload)
  if context.env and context.env.RASTO_TEST_MODE == "1" then return payload end
  error({ "Bu giriş yöntemi kapalı", 7 })
end, "AuthenticateDevice")

-- Diğer kimlik doğrulama yöntemleri kapalı (sahte/bot hesap riskini azaltır).
for _, api in ipairs({ "AuthenticateCustom", "AuthenticateEmail", "AuthenticateFacebook",
  "AuthenticateFacebookInstantGame", "AuthenticateApple", "AuthenticateGameCenter", "AuthenticateSteam" }) do
  nk.register_req_before(function(context, payload)
    error({ "Bu giriş yöntemi kapalı", 7 })
  end, api)
end

nk.logger_info("Rasto modülü yüklendi (Aşama 1)")
