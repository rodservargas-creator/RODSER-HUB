-- RODSER HUB - Autoapuntado + Antena + Sesión Guardada + Temporizador + Username Roblox + Minimizar/Mover
local Players = game:GetService("Players")
local UIS = game:GetService("UserInputService")
local RunService = game:GetService("RunService")
local HttpService = game:GetService("HttpService")

local player = Players.LocalPlayer
if not player then
	player = Players.PlayerAdded:Wait()
end
local playerGui = player:WaitForChild("PlayerGui", 10)
if not playerGui then return end

local CFG = {
	PASSWORD = "RODSER-NUEVA-24H",
	ControlUrl = "https://raw.githubusercontent.com/rodservargas-creator/RODSER-HUB/main/script/control.json",
	ClientLogUrl = "",
	SaveFile = "RodserHub_Session.json",
	ClientLogFile = "RodserHub_Clients.json",
	IconFallbackText = "🔪",
	AIM_MAX_DISTANCE_ALL = 350,
	AIM_MAX_DISTANCE_DUELS = 380,
	ANTENNA_MAX_DISTANCE = 260,
	AIM_CAPTURE_RADIUS_PX = 280,
	AIM_SMOOTH_MIN = 0.55,
	AIM_SMOOTH_MAX = 0.99,
	AIM_RESPONSIVENESS = 28,
	AIM_LEAD_TIME = 0.065,
	PAN_DRAG_THRESHOLD = 16,
	PAN_COOLDOWN_SECONDS = 0.28,
	REQUIRE_VISIBLE_FOR_AIM = true,
	CANDIDATE_REFRESH_SEC = 0.08,
	BIND_RENDER = "RodserHub_AimAntenna_Render",
	BIND_HEARTBEAT = "RodserHub_AimAntenna_Heartbeat",
}

local UI = {
	PANEL_BG   = Color3.fromRGB(14, 17, 27),
	CARD_BG    = Color3.fromRGB(24, 28, 43),
	BTN_BG     = Color3.fromRGB(38, 44, 66),
	ACCENT     = Color3.fromRGB(0, 210, 255),
	DUELS_C    = Color3.fromRGB(255, 145, 45),
	BOX_COLOR  = Color3.fromRGB(255, 65, 220),
	ON_COLOR   = Color3.fromRGB(0, 195, 115),
	OFF_COLOR  = Color3.fromRGB(165, 52, 65),
	FIRE_RED   = Color3.fromRGB(245, 58, 72),
	ANTENNA_C  = Color3.fromRGB(255, 210, 50),
	TEXT_MAIN  = Color3.fromRGB(245, 248, 255),
	TEXT_MUTED = Color3.fromRGB(168, 178, 205),
}

local LINE_PALETTE = {
	{ name = "Naranja",  color = Color3.fromRGB(255, 145, 45) },
	{ name = "Amarillo", color = Color3.fromRGB(255, 210, 50) },
	{ name = "Cian",     color = Color3.fromRGB(0, 225, 255) },
	{ name = "Lima",     color = Color3.fromRGB(70, 245, 125) },
	{ name = "Rojo",     color = Color3.fromRGB(255, 65, 85) },
	{ name = "Blanco",   color = Color3.fromRGB(245, 248, 255) },
}

local BOX_PALETTE = {
	{ name = "Magenta",  color = Color3.fromRGB(255, 65, 220) },
	{ name = "Cian",     color = Color3.fromRGB(0, 225, 255) },
	{ name = "Lima",     color = Color3.fromRGB(70, 245, 125) },
	{ name = "Ámbar",    color = Color3.fromRGB(255, 185, 45) },
	{ name = "Rojo",     color = Color3.fromRGB(255, 65, 85) },
	{ name = "Blanco",   color = Color3.fromRGB(245, 248, 255) },
}

local canFs = (type(isfile) == "function" and type(readfile) == "function" and type(writefile) == "function")

local function nowUnix()
	local ok, dt = pcall(function()
		return DateTime.now().UnixTimestamp
	end)
	if ok and type(dt) == "number" and dt > 0 then
		return math.floor(dt)
	end
	return os.time()
end

local function loadSession()
	local def = {
		unlocked = false,
		startTime = nil,
		passwordUsed = "",
		username = player.Name,
		displayName = player.DisplayName,
		userId = player.UserId,
	}
	if not canFs then return def end
	local ok, raw = pcall(function()
		if isfile(CFG.SaveFile) then
			return readfile(CFG.SaveFile)
		end
		return nil
	end)
	if ok and type(raw) == "string" and raw ~= "" then
		local dOk, data = pcall(function()
			return HttpService:JSONDecode(raw)
		end)
		if dOk and type(data) == "table" then
			return {
				unlocked = (data.unlocked == true),
				startTime = tonumber(data.startTime),
				passwordUsed = tostring(data.passwordUsed or ""),
				username = tostring(data.username or player.Name),
				displayName = tostring(data.displayName or player.DisplayName),
				userId = tonumber(data.userId) or player.UserId,
			}
		end
	end
	return def
end

local function saveSession(sess)
	if not canFs then return end
	pcall(function()
		writefile(CFG.SaveFile, HttpService:JSONEncode(sess))
	end)
end

local function recordClientAccess(passwordUsed)
	local payload = {
		username = player.Name,
		displayName = player.DisplayName,
		userId = player.UserId,
		passwordUsed = passwordUsed,
		timestamp = nowUnix(),
	}

	if CFG.ClientLogUrl and CFG.ClientLogUrl ~= "" then
		pcall(function()
			local body = HttpService:JSONEncode(payload)
			if type(http_request) == "function" then
				http_request({ Url = CFG.ClientLogUrl, Method = "POST", Headers = { ["Content-Type"] = "application/json" }, Body = body })
			elseif type(request) == "function" then
				request({ Url = CFG.ClientLogUrl, Method = "POST", Headers = { ["Content-Type"] = "application/json" }, Body = body })
			elseif type(syn) == "table" and type(syn.request) == "function" then
				syn.request({ Url = CFG.ClientLogUrl, Method = "POST", Headers = { ["Content-Type"] = "application/json" }, Body = body })
			else
				HttpService:PostAsync(CFG.ClientLogUrl, body, Enum.HttpContentType.ApplicationJson)
			end
		end)
	end

	if canFs then
		pcall(function()
			local list = {}
			if isfile(CFG.ClientLogFile) then
				local existing = readfile(CFG.ClientLogFile)
				local decOk, dec = pcall(function() return HttpService:JSONDecode(existing) end)
				if decOk and type(dec) == "table" then
					list = dec
				end
			end
			table.insert(list, payload)
			writefile(CFG.ClientLogFile, HttpService:JSONEncode(list))
		end)
	end
end

local session = loadSession()
local remoteLocked = false
local remotePaused = false

local function syncRemoteControl()
	if not CFG.ControlUrl or CFG.ControlUrl == "" then return end
	local ok, raw = pcall(function()
		local sep = string.find(CFG.ControlUrl, "?") and "&" or "?"
		return game:HttpGet(CFG.ControlUrl .. sep .. "t=" .. tostring(nowUnix()))
	end)
	if ok and type(raw) == "string" and raw ~= "" then
		local dOk, data = pcall(function() return HttpService:JSONDecode(raw) end)
		if dOk and type(data) == "table" then
			if type(data.public_key) == "string" and data.public_key ~= "" then
				CFG.PASSWORD = data.public_key
			end
			remoteLocked = (data.locked == true)
			remotePaused = (data.paused == true)
		end
	end
end
pcall(function() task.spawn(syncRemoteControl) end)

local state = {
	unlocked = (session.unlocked == true),
	aimOn = false,
	aimMode = "Duels", -- "Todo Juego" | "Duels"
	aimPart = "Cuerpo", -- "Cuerpo" | "Cabeza"
	aimSmoothPct = 65,
	antennaOn = true,
	lineColorIdx = 1,
	boxColorIdx = 1,
	minimized = false,
}

local function currentLineColorEntry()
	return LINE_PALETTE[state.lineColorIdx] or LINE_PALETTE[1]
end

local function currentBoxColorEntry()
	return BOX_PALETTE[state.boxColorIdx] or BOX_PALETTE[1]
end

local function formatElapsed(sec)
	local s = math.max(0, math.floor(sec))
	local h = math.floor(s / 3600)
	local m = math.floor((s % 3600) / 60)
	local seg = s % 60
	return string.format("%02d:%02d:%02d", h, m, seg)
end

--------------------------------------------------------------------
-- Interfaz (Arrastrable + Minimizable + Contraseña 1 vez + Timer)
--------------------------------------------------------------------
local oldGui = playerGui:FindFirstChild("RodserAimAntennaGui")
if oldGui then oldGui:Destroy() end

local gui = Instance.new("ScreenGui")
gui.Name = "RodserAimAntennaGui"
gui.ResetOnSpawn = false
gui.IgnoreGuiInset = true
gui.DisplayOrder = 999998
gui.ZIndexBehavior = Enum.ZIndexBehavior.Sibling
gui.Parent = playerGui

local function clampPos(frameObj, x, y)
	local scr = gui.AbsoluteSize
	local w = frameObj.AbsoluteSize.X > 0 and frameObj.AbsoluteSize.X or frameObj.Size.X.Offset
	local h = frameObj.AbsoluteSize.Y > 0 and frameObj.AbsoluteSize.Y or frameObj.Size.Y.Offset
	return math.clamp(x, 6, math.max(6, scr.X - w - 6)),
	       math.clamp(y, 6, math.max(6, scr.Y - h - 6))
end

local bubble = Instance.new("TextButton")
bubble.Name = "KnifeBubble"
bubble.Size = UDim2.fromOffset(52, 52)
bubble.Position = UDim2.fromOffset(20, 80)
bubble.BackgroundColor3 = UI.CARD_BG
bubble.Text = CFG.IconFallbackText
bubble.Font = Enum.Font.GothamBold
bubble.TextSize = 22
bubble.TextColor3 = UI.TEXT_MAIN
bubble.Active = true
bubble.Visible = false
bubble.ZIndex = 30
bubble.Parent = gui
Instance.new("UICorner", bubble).CornerRadius = UDim.new(1, 0)
local bStroke = Instance.new("UIStroke")
bStroke.Color = UI.ACCENT
bStroke.Thickness = 2
bStroke.Parent = bubble

local panel = Instance.new("Frame")
panel.Name = "MainPanel"
panel.Size = UDim2.fromOffset(252, 214)
panel.Position = UDim2.fromOffset(20, 80)
panel.BackgroundColor3 = UI.PANEL_BG
panel.BorderSizePixel = 0
panel.Active = true
panel.Visible = true
panel.ZIndex = 20
panel.Parent = gui
Instance.new("UICorner", panel).CornerRadius = UDim.new(0, 12)
local pStroke = Instance.new("UIStroke")
pStroke.Color = UI.ACCENT
pStroke.Thickness = 1.5
pStroke.Parent = panel

local dragBar = Instance.new("Frame")
dragBar.Name = "DragBar"
dragBar.Size = UDim2.new(1, 0, 0, 28)
dragBar.Position = UDim2.fromOffset(0, 0)
dragBar.BackgroundColor3 = UI.CARD_BG
dragBar.BorderSizePixel = 0
dragBar.Active = true
dragBar.ZIndex = 21
dragBar.Parent = panel
Instance.new("UICorner", dragBar).CornerRadius = UDim.new(0, 12)

local gripPill = Instance.new("Frame")
gripPill.Size = UDim2.fromOffset(38, 4)
gripPill.Position = UDim2.new(0.5, -19, 0.5, -2)
gripPill.BackgroundColor3 = UI.TEXT_MUTED
gripPill.BorderSizePixel = 0
gripPill.ZIndex = 22
gripPill.Parent = dragBar
Instance.new("UICorner", gripPill).CornerRadius = UDim.new(1, 0)

local minBtn = Instance.new("TextButton")
minBtn.Name = "MinBtn"
minBtn.Size = UDim2.fromOffset(26, 20)
minBtn.AnchorPoint = Vector2.new(1, 0.5)
minBtn.Position = UDim2.new(1, -6, 0.5, 0)
minBtn.BackgroundColor3 = UI.BTN_BG
minBtn.Text = "–"
minBtn.Font = Enum.Font.GothamBold
minBtn.TextSize = 15
minBtn.TextColor3 = UI.TEXT_MAIN
minBtn.ZIndex = 23
minBtn.Parent = dragBar
Instance.new("UICorner", minBtn).CornerRadius = UDim.new(0, 6)

local timerLabel = Instance.new("TextLabel")
timerLabel.Size = UDim2.new(1, -16, 0, 18)
timerLabel.Position = UDim2.fromOffset(8, 30)
timerLabel.BackgroundTransparency = 1
timerLabel.Font = Enum.Font.GothamBold
timerLabel.TextSize = 11
timerLabel.TextColor3 = UI.ACCENT
timerLabel.TextXAlignment = Enum.TextXAlignment.Center
timerLabel.Text = "Tiempo: 00:00:00 · @" .. tostring(session.username or player.Name)
timerLabel.ZIndex = 21
timerLabel.Parent = panel

local lockFrame = Instance.new("Frame")
lockFrame.Size = UDim2.new(1, -16, 1, -52)
lockFrame.Position = UDim2.fromOffset(8, 50)
lockFrame.BackgroundTransparency = 1
lockFrame.ZIndex = 21
lockFrame.Parent = panel

local passBox = Instance.new("TextBox")
passBox.Size = UDim2.new(1, 0, 0, 34)
passBox.Position = UDim2.fromOffset(0, 8)
passBox.BackgroundColor3 = UI.CARD_BG
passBox.PlaceholderText = "Contraseña..."
passBox.PlaceholderColor3 = UI.TEXT_MUTED
passBox.ClearTextOnFocus = false
passBox.Text = ""
passBox.Font = Enum.Font.GothamBold
passBox.TextSize = 13
passBox.TextColor3 = UI.TEXT_MAIN
passBox.ZIndex = 22
passBox.Parent = lockFrame
Instance.new("UICorner", passBox).CornerRadius = UDim.new(0, 8)

local enterBtn = Instance.new("TextButton")
enterBtn.Size = UDim2.new(1, 0, 0, 34)
enterBtn.Position = UDim2.fromOffset(0, 50)
enterBtn.BackgroundColor3 = UI.ACCENT
enterBtn.Text = "Entrar"
enterBtn.Font = Enum.Font.GothamBold
enterBtn.TextSize = 13
enterBtn.TextColor3 = UI.PANEL_BG
enterBtn.ZIndex = 22
enterBtn.Parent = lockFrame
Instance.new("UICorner", enterBtn).CornerRadius = UDim.new(0, 8)

local ctrlFrame = Instance.new("Frame")
ctrlFrame.Size = UDim2.new(1, -16, 1, -52)
ctrlFrame.Position = UDim2.fromOffset(8, 50)
ctrlFrame.BackgroundTransparency = 1
ctrlFrame.Visible = false
ctrlFrame.ZIndex = 21
ctrlFrame.Parent = panel

local aimBtn = Instance.new("TextButton")
aimBtn.Size = UDim2.new(1, 0, 0, 36)
aimBtn.Position = UDim2.fromOffset(0, 2)
aimBtn.BackgroundColor3 = UI.OFF_COLOR
aimBtn.Text = "AUTOAPUNTADO: OFF"
aimBtn.Font = Enum.Font.GothamBold
aimBtn.TextSize = 12
aimBtn.TextColor3 = UI.TEXT_MAIN
aimBtn.ZIndex = 22
aimBtn.Parent = ctrlFrame
Instance.new("UICorner", aimBtn).CornerRadius = UDim.new(0, 8)

local partBtn = Instance.new("TextButton")
partBtn.Size = UDim2.new(0.48, 0, 0, 34)
partBtn.Position = UDim2.fromOffset(0, 44)
partBtn.BackgroundColor3 = UI.BTN_BG
partBtn.Text = "Zona: Cuerpo"
partBtn.Font = Enum.Font.GothamBold
partBtn.TextSize = 11
partBtn.TextColor3 = UI.TEXT_MAIN
partBtn.ZIndex = 22
partBtn.Parent = ctrlFrame
Instance.new("UICorner", partBtn).CornerRadius = UDim.new(0, 8)

local antBtn = Instance.new("TextButton")
antBtn.Size = UDim2.new(0.48, 0, 0, 34)
antBtn.Position = UDim2.new(0.52, 0, 0, 44)
antBtn.BackgroundColor3 = UI.ON_COLOR
antBtn.Text = "Antena: ON"
antBtn.Font = Enum.Font.GothamBold
antBtn.TextSize = 11
antBtn.TextColor3 = UI.TEXT_MAIN
antBtn.ZIndex = 22
antBtn.Parent = ctrlFrame
Instance.new("UICorner", antBtn).CornerRadius = UDim.new(0, 8)

local modeBtn = Instance.new("TextButton")
modeBtn.Size = UDim2.new(1, 0, 0, 32)
modeBtn.Position = UDim2.fromOffset(0, 84)
modeBtn.BackgroundColor3 = UI.DUELS_C
modeBtn.Text = "Modo: Duels"
modeBtn.Font = Enum.Font.GothamBold
modeBtn.TextSize = 11
modeBtn.TextColor3 = UI.PANEL_BG
modeBtn.ZIndex = 22
modeBtn.Parent = ctrlFrame
Instance.new("UICorner", modeBtn).CornerRadius = UDim.new(0, 8)

local function setMinimized(min)
	state.minimized = min
	if min then
		local bx, by = clampPos(bubble, panel.AbsolutePosition.X, panel.AbsolutePosition.Y)
		bubble.Position = UDim2.fromOffset(bx, by)
		panel.Visible = false
		bubble.Visible = true
	else
		local px, py = clampPos(panel, bubble.AbsolutePosition.X, bubble.AbsolutePosition.Y)
		panel.Position = UDim2.fromOffset(px, py)
		bubble.Visible = false
		panel.Visible = true
	end
end

do
	local draggingPanel, draggingBubble = false, false
	local movedBubble = false
	local dInput = nil
	local dStart = Vector3.new(0, 0, 0)
	local sPos = UDim2.new()

	dragBar.InputBegan:Connect(function(inp)
		if inp.UserInputType == Enum.UserInputType.MouseButton1 or inp.UserInputType == Enum.UserInputType.Touch then
			local pt = Vector2.new(inp.Position.X, inp.Position.Y)
			local mPos = minBtn.AbsolutePosition
			local mSize = minBtn.AbsoluteSize
			if pt.X >= mPos.X and pt.X <= mPos.X + mSize.X and pt.Y >= mPos.Y and pt.Y <= mPos.Y + mSize.Y then
				return
			end
			draggingPanel, draggingBubble = true, false
			dStart, sPos, dInput = inp.Position, panel.Position, inp
			inp.Changed:Connect(function()
				if inp.UserInputState == Enum.UserInputState.End then
					draggingPanel = false
				end
			end)
		end
	end)

	bubble.InputBegan:Connect(function(inp)
		if inp.UserInputType == Enum.UserInputType.MouseButton1 or inp.UserInputType == Enum.UserInputType.Touch then
			draggingBubble, draggingPanel, movedBubble = true, false, false
			dStart, sPos, dInput = inp.Position, bubble.Position, inp
			inp.Changed:Connect(function()
				if inp.UserInputState == Enum.UserInputState.End then
					draggingBubble = false
					if not movedBubble then
						setMinimized(false)
					end
				end
			end)
		end
	end)

	UIS.InputChanged:Connect(function(inp)
		if inp.UserInputType == Enum.UserInputType.MouseMovement or inp.UserInputType == Enum.UserInputType.Touch then
			if (draggingPanel or draggingBubble) and (inp == dInput or dInput == nil) then
				local delta = inp.Position - dStart
				if draggingBubble and delta.Magnitude > 6 then
					movedBubble = true
				end
				if draggingPanel then
					local nx, ny = clampPos(panel, sPos.X.Offset + delta.X, sPos.Y.Offset + delta.Y)
					panel.Position = UDim2.fromOffset(nx, ny)
				elseif draggingBubble then
					local nx, ny = clampPos(bubble, sPos.X.Offset + delta.X, sPos.Y.Offset + delta.Y)
					bubble.Position = UDim2.fromOffset(nx, ny)
				end
			end
		end
	end)
end

minBtn.Activated:Connect(function()
	setMinimized(true)
end)

local function refreshCtrlUI()
	aimBtn.Text = state.aimOn and "AUTOAPUNTADO: ON" or "AUTOAPUNTADO: OFF"
	aimBtn.BackgroundColor3 = state.aimOn and UI.ON_COLOR or UI.OFF_COLOR
	bStroke.Color = state.aimOn and UI.ON_COLOR or UI.ACCENT
	partBtn.Text = "Zona: " .. state.aimPart
	antBtn.Text = state.antennaOn and "Antena: ON" or "Antena: OFF"
	antBtn.BackgroundColor3 = state.antennaOn and UI.ON_COLOR or UI.BTN_BG
	modeBtn.Text = "Modo: " .. state.aimMode
	modeBtn.BackgroundColor3 = (state.aimMode == "Duels") and UI.DUELS_C or UI.ACCENT
end

local function activateSession()
	state.unlocked = true
	if not session.startTime then
		session.startTime = nowUnix()
	end
	session.unlocked = true
	session.username = player.Name
	session.displayName = player.DisplayName
	session.userId = player.UserId
	saveSession(session)
	lockFrame.Visible = false
	ctrlFrame.Visible = true
	refreshCtrlUI()
end

if state.unlocked then
	activateSession()
end

enterBtn.Activated:Connect(function()
	pcall(syncRemoteControl)
	if remoteLocked then
		passBox.Text = ""
		passBox.PlaceholderText = "Script apagado"
		return
	end
	local typed = string.gsub(passBox.Text or "", "^%s*(.-)%s*$", "%1")
	if typed == CFG.PASSWORD then
		session.passwordUsed = typed
		session.startTime = session.startTime or nowUnix()
		activateSession()
		pcall(recordClientAccess, typed)
	else
		passBox.Text = ""
		passBox.PlaceholderText = "Clave incorrecta"
	end
end)

aimBtn.Activated:Connect(function()
	if not state.unlocked or remoteLocked or remotePaused then return end
	state.aimOn = not state.aimOn
	refreshCtrlUI()
end)

partBtn.Activated:Connect(function()
	state.aimPart = (state.aimPart == "Cuerpo") and "Cabeza" or "Cuerpo"
	refreshCtrlUI()
end)

antBtn.Activated:Connect(function()
	state.antennaOn = not state.antennaOn
	refreshCtrlUI()
end)

modeBtn.Activated:Connect(function()
	state.aimMode = (state.aimMode == "Duels") and "Todo Juego" or "Duels"
	refreshCtrlUI()
end)

task.spawn(function()
	while gui and gui.Parent do
		local who = session.username or player.Name
		if state.unlocked and session.startTime then
			timerLabel.Text = "Tiempo: " .. formatElapsed(nowUnix() - session.startTime) .. " · @" .. tostring(who)
		else
			timerLabel.Text = "Tiempo: 00:00:00 · @" .. tostring(who)
		end
		task.wait(1)
	end
end)

--------------------------------------------------------------------
-- Detección de rivales (Duels + Respaldo Global Todo Juego)
--------------------------------------------------------------------
local TEAM_ATTR_KEYS = { "Team", "TeamId", "TeamName", "TeamColor", "Color", "Squad", "Group", "Side", "Faction" }

local function colorKey(c3)
	if typeof(c3) ~= "Color3" then return nil end
	return string.format("%d_%d_%d",
		math.floor(c3.R * 255 + 0.5),
		math.floor(c3.G * 255 + 0.5),
		math.floor(c3.B * 255 + 0.5)
	)
end

local function collectColorKeys(inst)
	local keys = {}
	if not inst then return keys end

	if inst:IsA("Player") then
		if inst.Team then keys["team:" .. inst.Team.Name] = true end
		if inst.TeamColor then keys["brick:" .. inst.TeamColor.Name] = true end
	end

	for _, k in ipairs(TEAM_ATTR_KEYS) do
		local v = inst:GetAttribute(k)
		if v ~= nil then
			if typeof(v) == "Color3" then
				keys["c3:" .. colorKey(v)] = true
			elseif typeof(v) == "BrickColor" then
				keys["brick:" .. v.Name] = true
			elseif tostring(v) ~= "" then
				keys["attr:" .. string.lower(tostring(v))] = true
			end
		end
	end

	if inst:IsA("Model") then
		local torso = inst:FindFirstChild("UpperTorso") or inst:FindFirstChild("Torso")
		if torso and torso:IsA("BasePart") then
			keys["partc3:" .. colorKey(torso.Color)] = true
			keys["partbc:" .. torso.BrickColor.Name] = true
		end
		local hl = inst:FindFirstChildOfClass("Highlight")
		if hl and hl.FillColor then
			keys["hl:" .. colorKey(hl.FillColor)] = true
		end
	end

	return keys
end

local function sharesColorOrTeam(a, b)
	for k, _ in pairs(a) do
		if b[k] then return true end
	end
	return false
end

local function isSameTeamOrColor(otherPlayer, otherModel)
	if otherPlayer == player or otherModel == player.Character then return true end
	if otherPlayer and player.Team and otherPlayer.Team then
		return otherPlayer.Team == player.Team
	end
	if otherPlayer and player.TeamColor and otherPlayer.TeamColor and not player.Team then
		if otherPlayer.TeamColor == player.TeamColor then return true end
	end

	local myKeys = collectColorKeys(player)
	if player.Character then
		for k, _ in pairs(collectColorKeys(player.Character)) do myKeys[k] = true end
	end

	local otherKeys = {}
	if otherPlayer then
		for k, _ in pairs(collectColorKeys(otherPlayer)) do otherKeys[k] = true end
	end
	if otherModel then
		for k, _ in pairs(collectColorKeys(otherModel)) do otherKeys[k] = true end
	end

	return sharesColorOrTeam(myKeys, otherKeys)
end

local function cleanTargetName(rawName, isPlayer)
	if typeof(rawName) == "string" and rawName ~= "" then return rawName end
	return isPlayer and "Rival" or "Objetivo"
end

local function getAnchoredBodyPoint(model)
	if not model then return nil, nil, nil, Vector3.zero, nil end
	local root = model:FindFirstChild("HumanoidRootPart") or model.PrimaryPart
	local torso = model:FindFirstChild("UpperTorso") or model:FindFirstChild("Torso") or root
	local head = model:FindFirstChild("Head")

	local anchorPart = root or torso or head or model:FindFirstChildWhichIsA("BasePart", true)
	if not anchorPart then return nil, nil, nil, Vector3.zero, nil end

	local basePos = anchorPart.Position
	local pivotOk, pivotCf = pcall(function() return model:GetPivot() end)
	if pivotOk and pivotCf then
		basePos = pivotCf.Position
	end

	local aimPart = (state.aimPart == "Cabeza" and head and head:IsA("BasePart") and head)
		or (torso and torso:IsA("BasePart") and torso)
		or anchorPart

	local aimPos
	if state.aimPart == "Cuerpo" then
		aimPos = (torso and torso:IsA("BasePart") and torso.Position) or basePos
	else
		aimPos = (head and head:IsA("BasePart") and head.Position) or (basePos + Vector3.new(0, 1.35, 0))
	end

	local vel = (anchorPart:IsA("BasePart") and anchorPart.AssemblyLinearVelocity) or Vector3.zero
	return anchorPart, basePos, aimPos, vel, aimPart
end

local function isModelAlive(model)
	local hum = model:FindFirstChildOfClass("Humanoid")
	if hum then
		return hum.Health > 0 or hum.MaxHealth <= 0
	end
	return true
end

local rayParams = RaycastParams.new()
rayParams.FilterType = Enum.RaycastFilterType.Exclude
rayParams.IgnoreWater = true

local function isTargetVisible(originPos, targetPos, targetModel)
	if not targetModel then return true end
	local ignore = {}
	if player.Character then table.insert(ignore, player.Character) end
	rayParams.FilterDescendantsInstances = ignore

	local dir = targetPos - originPos
	if dir.Magnitude < 0.2 then return true end

	local hit = workspace:Raycast(originPos, dir, rayParams)
	if not hit or not hit.Instance then return true end
	return hit.Instance:IsDescendantOf(targetModel)
end

local function rivalCandidates(originPos, maxDist, mode)
	local filtered, fallbackAll, seenModels = {}, {}, {}
	local isDuels = (mode == "Duels")

	for _, p in ipairs(Players:GetPlayers()) do
		if p ~= player then
			local c = p.Character
			if c and c ~= player.Character and isModelAlive(c) then
				local anchorPart, basePos, aimPos, vel, aimPart = getAnchoredBodyPoint(c)
				if anchorPart and basePos and aimPos then
					local d = (basePos - originPos).Magnitude
					if d <= maxDist then
						seenModels[c] = true
						local entry = {
							model = c,
							root = anchorPart,
							anchorPos = basePos,
							aimPart = aimPart,
							aimPos = aimPos,
							vel = vel,
							name = cleanTargetName(p.DisplayName ~= "" and p.DisplayName or p.Name, true),
							player = p,
							dist = d,
						}
						table.insert(fallbackAll, entry)
						if not isDuels or (not isSameTeamOrColor(p, c)) then
							table.insert(filtered, entry)
						end
					end
				end
			end
		end
	end

	for _, desc in ipairs(workspace:GetDescendants()) do
		if desc:IsA("Humanoid") and (desc.Health > 0 or desc.MaxHealth <= 0) then
			local m = desc.Parent
			if m and m:IsA("Model") and not seenModels[m] and m ~= player.Character then
				local anchorPart, basePos, aimPos, vel, aimPart = getAnchoredBodyPoint(m)
				if anchorPart and basePos and aimPos then
					local d = (basePos - originPos).Magnitude
					if d <= maxDist then
						seenModels[m] = true
						local entry = {
							model = m,
							root = anchorPart,
							anchorPos = basePos,
							aimPart = aimPart,
							aimPos = aimPos,
							vel = vel,
							name = cleanTargetName(m.Name, false),
							player = nil,
							dist = d,
						}
						table.insert(fallbackAll, entry)
						if not isDuels or (not isSameTeamOrColor(nil, m)) then
							table.insert(filtered, entry)
						end
					end
				end
			end
		end
	end

	local result = isDuels and filtered or ((#filtered > 0) and filtered or fallbackAll)
	table.sort(result, function(a, b) return a.dist < b.dist end)
	return result
end

--------------------------------------------------------------------
-- Antena, cuadrito, punto y distancia en metros
--------------------------------------------------------------------
local antennaLayer = Instance.new("Frame")
antennaLayer.Name = "Antenitas"
antennaLayer.Size = UDim2.fromScale(1, 1)
antennaLayer.BackgroundTransparency = 1
antennaLayer.Visible = false
antennaLayer.ZIndex = 2
antennaLayer.Parent = gui

local tracerPool = {}
local function getTracer(idx)
	local entry = tracerPool[idx]
	if entry then return entry end

	local box = Instance.new("Frame")
	box.Name = "EnemyBox"
	box.AnchorPoint = Vector2.new(0.5, 0.5)
	box.BackgroundColor3 = UI.BOX_COLOR
	box.BackgroundTransparency = 0.90
	box.BorderSizePixel = 0
	box.Visible = false
	box.ZIndex = 3
	box.Parent = antennaLayer
	Instance.new("UICorner", box).CornerRadius = UDim.new(0, 4)

	local boxStroke = Instance.new("UIStroke")
	boxStroke.Color = UI.BOX_COLOR
	boxStroke.Thickness = 1.6
	boxStroke.Transparency = 0.05
	boxStroke.ApplyStrokeMode = Enum.ApplyStrokeMode.Border
	boxStroke.Parent = box

	local line = Instance.new("Frame")
	line.Name = "TracerLine"
	line.Size = UDim2.fromOffset(2, 2)
	line.AnchorPoint = Vector2.new(0.5, 0.5)
	line.BackgroundColor3 = UI.ANTENNA_C
	line.BorderSizePixel = 0
	line.BackgroundTransparency = 0.15
	line.Visible = false
	line.ZIndex = 2
	line.Parent = antennaLayer

	local dot = Instance.new("Frame")
	dot.Name = "AimDot"
	dot.Size = UDim2.fromOffset(7, 7)
	dot.AnchorPoint = Vector2.new(0.5, 0.5)
	dot.BackgroundColor3 = UI.FIRE_RED
	dot.BorderSizePixel = 0
	dot.Visible = false
	dot.ZIndex = 4
	dot.Parent = antennaLayer
	Instance.new("UICorner", dot).CornerRadius = UDim.new(1, 0)

	local tag = Instance.new("TextLabel")
	tag.Name = "DistTag"
	tag.Size = UDim2.fromOffset(160, 14)
	tag.AnchorPoint = Vector2.new(0.5, 1)
	tag.BackgroundTransparency = 1
	tag.Font = Enum.Font.GothamBold
	tag.TextSize = 10
	tag.TextColor3 = UI.BOX_COLOR
	tag.TextXAlignment = Enum.TextXAlignment.Center
	tag.TextStrokeTransparency = 0.25
	tag.Visible = false
	tag.ZIndex = 5
	tag.Parent = antennaLayer

	entry = { box = box, boxStroke = boxStroke, line = line, dot = dot, tag = tag }
	tracerPool[idx] = entry
	return entry
end

local function hideAllTracers()
	antennaLayer.Visible = false
	for _, entry in ipairs(tracerPool) do
		entry.box.Visible = false
		entry.line.Visible = false
		entry.dot.Visible = false
		entry.tag.Visible = false
	end
end

local function updateAntennas(cam, rivalList)
	if not state.unlocked or not state.antennaOn or not cam then
		hideAllTracers()
		return
	end
	antennaLayer.Visible = true
	local screenSize = cam.ViewportSize
	local origin2D = Vector2.new(screenSize.X * 0.5, screenSize.Y * 0.88)
	local maxCount = math.max(#tracerPool, #rivalList)
	local modeTag = (state.aimMode == "Duels") and "[Duel] " or "[All] "
	local lineCol = currentLineColorEntry().color
	local boxCol = currentBoxColorEntry().color

	for i = 1, maxCount do
		local entry = getTracer(i)
		local obj = rivalList[i]
		if not obj then
			entry.box.Visible = false
			entry.line.Visible = false
			entry.dot.Visible = false
			entry.tag.Visible = false
		else
			local anchorWorld = obj.anchorPos or (obj.root and obj.root.Position) or obj.aimPos
			local anchorScr, anchorOnScreen = cam:WorldToViewportPoint(anchorWorld)

			if not anchorOnScreen or anchorScr.Z <= 0.1 then
				entry.box.Visible = false
				entry.line.Visible = false
				entry.dot.Visible = false
				entry.tag.Visible = false
			else
				local anchored2D = Vector2.new(anchorScr.X, anchorScr.Y)
				local boxH = math.clamp(2200 / math.max(6, anchorScr.Z), 22, 160)
				local boxW = boxH * 0.65

				entry.box.Visible = true
				entry.box.Size = UDim2.fromOffset(boxW, boxH)
				entry.box.Position = UDim2.fromOffset(anchored2D.X, anchored2D.Y)
				entry.box.BackgroundColor3 = boxCol
				entry.boxStroke.Color = boxCol

				entry.dot.Visible = true
				entry.dot.Position = UDim2.fromOffset(anchored2D.X, anchored2D.Y)
				entry.dot.BackgroundColor3 = UI.FIRE_RED
				entry.dot.Size = UDim2.fromOffset(7, 7)

				local delta = anchored2D - origin2D
				local distPx = delta.Magnitude

				if distPx < 4 then
					entry.line.Visible = false
				else
					entry.line.Visible = true
					entry.line.BackgroundColor3 = lineCol
					entry.line.Size = UDim2.fromOffset(distPx, 2)
					entry.line.Position = UDim2.fromOffset((origin2D.X + anchored2D.X) * 0.5, (origin2D.Y + anchored2D.Y) * 0.5)
					entry.line.Rotation = math.deg(math.atan2(delta.Y, delta.X))
				end

				local topEdgeY = anchored2D.Y - (boxH * 0.5) - 3
				entry.tag.Visible = true
				entry.tag.TextColor3 = boxCol
				entry.tag.Position = UDim2.fromOffset(anchored2D.X, math.max(16, topEdgeY))
				entry.tag.Text = modeTag .. obj.name .. " " .. math.floor(obj.dist) .. "m"
			end
		end
	end
end

--------------------------------------------------------------------
-- Autoapuntado potenciado + Despegue limpio al mover cámara
--------------------------------------------------------------------
local panCooldownUntil = 0
local lastTouchPos = {}
local cachedCandidates = {}
local lastCandidateScan = 0

local function invalidateCandidateCache()
	lastCandidateScan = 0
	cachedCandidates = {}
end

Players.PlayerAdded:Connect(invalidateCandidateCache)
Players.PlayerRemoving:Connect(invalidateCandidateCache)
if player.CharacterAdded then
	player.CharacterAdded:Connect(invalidateCandidateCache)
end

local function getPos2D(input)
	return Vector2.new(input.Position.X, input.Position.Y)
end

local function isJoystickTouch(pos2D)
	local scr = gui.AbsoluteSize
	return pos2D.X <= (scr.X * 0.35) and pos2D.Y >= (scr.Y * 0.45)
end

local function notifyPanMovement(delta2D)
	if delta2D.Magnitude >= CFG.PAN_DRAG_THRESHOLD then
		panCooldownUntil = os.clock() + CFG.PAN_COOLDOWN_SECONDS
	end
end

local function getCandidatesCached(originPos, maxDist, mode, force)
	local now = os.clock()
	if force or (now - lastCandidateScan) >= CFG.CANDIDATE_REFRESH_SEC then
		cachedCandidates = rivalCandidates(originPos, maxDist, mode)
		lastCandidateScan = now
	end
	return cachedCandidates
end

local function findVisibleRivalInCircle(cam, rivalList)
	if not cam or #rivalList == 0 then return nil end
	local viewport = cam.ViewportSize
	local center = Vector2.new(viewport.X * 0.5, viewport.Y * 0.5)
	local camPos = cam.CFrame.Position
	local best = nil
	local bestScore = math.huge

	for _, r in ipairs(rivalList) do
		if r.model and r.model.Parent and isModelAlive(r.model) then
			local _, basePos, aimPos, vel, aimPart = getAnchoredBodyPoint(r.model)
			if aimPos then
				r.anchorPos = basePos or r.anchorPos
				r.aimPos = aimPos
				r.vel = vel
				r.aimPart = aimPart
				r.dist = (r.anchorPos - camPos).Magnitude
				local visibleOk = (not CFG.REQUIRE_VISIBLE_FOR_AIM) or isTargetVisible(camPos, aimPos, r.model)
				if visibleOk then
					local scr, onScreen = cam:WorldToViewportPoint(aimPos)
					if onScreen and scr.Z > 0 then
						local pxDist = (Vector2.new(scr.X, scr.Y) - center).Magnitude
						if pxDist <= CFG.AIM_CAPTURE_RADIUS_PX then
							local score = pxDist + (r.dist * 0.25)
							if score < bestScore then
								bestScore = score
								best = r
							end
						end
					end
				end
			end
		end
	end

	return best
end

local function currentStickAlpha(dt)
	local ratio = math.clamp((state.aimSmoothPct - 10) / (85 - 10), 0, 1)
	local baseAlpha = CFG.AIM_SMOOTH_MIN + ratio * (CFG.AIM_SMOOTH_MAX - CFG.AIM_SMOOTH_MIN)
	local frameAlpha = 1 - math.exp(-CFG.AIM_RESPONSIVENESS * math.max(dt or (1/60), 1/240))
	return math.clamp(math.max(baseAlpha, frameAlpha), 0.1, 1)
end

local function applyAimToCamera(cam, rivalList, dt)
	if not state.unlocked or remoteLocked or remotePaused or not state.aimOn or not cam then return end
	if os.clock() < panCooldownUntil then return end

	local originPos = cam.CFrame.Position
	local target = findVisibleRivalInCircle(cam, rivalList)
	if not target or not target.aimPos then return end

	local predictedPos = target.aimPos + ((target.vel or Vector3.zero) * CFG.AIM_LEAD_TIME)
	local toTarget = predictedPos - originPos
	if toTarget.Magnitude < 0.05 then return end

	local currentLook = cam.CFrame.LookVector
	local desiredLook = toTarget.Unit
	local blendedLook = currentLook:Lerp(desiredLook, currentStickAlpha(dt))
	if blendedLook.Magnitude > 0.001 then
		local finalLook = blendedLook.Unit
		local rightVec = finalLook:Cross(Vector3.yAxis)
		if rightVec.Magnitude < 0.001 then
			rightVec = Vector3.xAxis
		else
			rightVec = rightVec.Unit
		end
		local upVec = rightVec:Cross(finalLook).Unit
		cam.CFrame = CFrame.fromMatrix(originPos, rightVec, upVec, -finalLook)
	end
end

UIS.InputChanged:Connect(function(input)
	local pos2D = getPos2D(input)
	if input.UserInputType == Enum.UserInputType.Touch then
		local prev = lastTouchPos[input]
		lastTouchPos[input] = pos2D
		if prev then
			local stepDelta = pos2D - prev
			if not isJoystickTouch(pos2D) then
				notifyPanMovement(stepDelta)
			end
		end
	elseif input.UserInputType == Enum.UserInputType.MouseMovement then
		notifyPanMovement(Vector2.new(input.Delta.X, input.Delta.Y))
	end
end)

UIS.InputBegan:Connect(function(input)
	if input.UserInputType == Enum.UserInputType.Touch then
		lastTouchPos[input] = getPos2D(input)
	end
end)

UIS.InputEnded:Connect(function(input)
	if input.UserInputType == Enum.UserInputType.Touch then
		lastTouchPos[input] = nil
	end
end)

local function updateRenderLoop(dt)
	local cam = workspace.CurrentCamera
	if not state.unlocked or remoteLocked or remotePaused or not cam then
		hideAllTracers()
		return
	end

	local originPos = cam.CFrame.Position
	local maxDist = math.max(
		CFG.ANTENNA_MAX_DISTANCE,
		(state.aimMode == "Duels") and CFG.AIM_MAX_DISTANCE_DUELS or CFG.AIM_MAX_DISTANCE_ALL
	)
	local candidates = getCandidatesCached(originPos, maxDist, state.aimMode, false)

	if state.antennaOn then
		local tracerList = {}
		for _, c in ipairs(candidates) do
			if c.dist <= CFG.ANTENNA_MAX_DISTANCE then
				table.insert(tracerList, c)
			end
		end
		updateAntennas(cam, tracerList)
	else
		hideAllTracers()
	end

	if state.aimOn then
		applyAimToCamera(cam, candidates, dt)
	end
end

local function updateHeartbeatLoop(dt)
	if not state.unlocked or remoteLocked or remotePaused or not state.aimOn then return end
	if os.clock() < panCooldownUntil then return end
	local cam = workspace.CurrentCamera
	if not cam then return end

	if #cachedCandidates > 0 then
		applyAimToCamera(cam, cachedCandidates, dt)
	end
end

pcall(function() RunService:UnbindFromRenderStep(CFG.BIND_RENDER) end)
RunService:BindToRenderStep(CFG.BIND_RENDER, Enum.RenderPriority.Last.Value, updateRenderLoop)

pcall(function() RunService:UnbindFromHeartbeat(CFG.BIND_HEARTBEAT) end)
RunService:BindToHeartbeat(CFG.BIND_HEARTBEAT, updateHeartbeatLoop)
