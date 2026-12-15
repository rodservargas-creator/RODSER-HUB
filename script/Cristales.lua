-- RODSER HUB - Detector de Cristal Verdadero vs. Falso (UI garantizada)
local Players = game:GetService("Players")
local UIS = game:GetService("UserInputService")
local HttpService = game:GetService("HttpService")
local CoreGui = game:GetService("CoreGui")

local player = Players.LocalPlayer
if not player then
	local startWait = os.clock()
	while not Players.LocalPlayer and (os.clock() - startWait) < 10 do
		task.wait(0.05)
	end
	player = Players.LocalPlayer
end
if not player then return end

local function getUiParent()
	local pg = player:FindFirstChildOfClass("PlayerGui") or player:FindFirstChild("PlayerGui")
	if not pg then
		local ok, waited = pcall(function()
			return player:WaitForChild("PlayerGui", 8)
		end)
		if ok and waited then pg = waited end
	end
	if pg then return pg end

	local cgOk, cg = pcall(function()
		return CoreGui
	end)
	return cgOk and cg or nil
end

local uiParent = getUiParent()
if not uiParent then return end

local CFG = {
	PASSWORD = "RODSER-NUEVA-24H",
	ControlUrl = "https://raw.githubusercontent.com/rodservargas-creator/RODSER-HUB/main/script/control.json",
	SaveFile = "RodserHub_Session.json",
	IconOffAssetId = "",
	IconOnAssetId = "",
	IconOffText = "🪜",
	IconOnText = "🪟",
	TRUE_GLASS_COLOR = Color3.fromRGB(0, 255, 110),
	SCAN_INTERVAL = 0.6,
}

local UI = {
	PANEL_BG   = Color3.fromRGB(14, 17, 27),
	CARD_BG    = Color3.fromRGB(24, 28, 43),
	BTN_BG     = Color3.fromRGB(38, 44, 66),
	ACCENT     = Color3.fromRGB(0, 210, 255),
	ON_COLOR   = Color3.fromRGB(0, 195, 115),
	OFF_COLOR  = Color3.fromRGB(165, 52, 65),
	TEXT_MAIN  = Color3.fromRGB(245, 248, 255),
	TEXT_MUTED = Color3.fromRGB(168, 178, 205),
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

local function safeJsonDecode(raw)
	if type(raw) ~= "string" or raw == "" then return nil end
	local ok, res = pcall(function()
		return HttpService:JSONDecode(raw)
	end)
	if ok and type(res) == "table" then
		return res
	end
	return nil
end

local function loadSession()
	local def = {
		unlocked = false,
		startTime = nil,
		passwordUsed = "",
		username = player.Name,
	}
	if not canFs then return def end
	local ok, raw = pcall(function()
		if isfile(CFG.SaveFile) then
			return readfile(CFG.SaveFile)
		end
		return nil
	end)
	if ok and type(raw) == "string" and raw ~= "" then
		local data = safeJsonDecode(raw)
		if data then
			return {
				unlocked = (data.unlocked == true),
				startTime = tonumber(data.startTime),
				passwordUsed = tostring(data.passwordUsed or ""),
				username = tostring(data.username or player.Name),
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
		local data = safeJsonDecode(raw)
		if data then
			if type(data.public_key) == "string" and data.public_key ~= "" then
				CFG.PASSWORD = data.public_key
			end
			remoteLocked = (data.locked == true)
			remotePaused = (data.paused == true)
		end
	end
end

local function isSessionValid(sess)
	if not sess or sess.unlocked ~= true then return false end
	if sess.passwordUsed ~= "" and sess.passwordUsed ~= CFG.PASSWORD then
		return false
	end
	return true
end

local state = {
	unlocked = isSessionValid(session),
	detectorOn = true,
	minimized = false,
}

local function formatElapsed(sec)
	local s = math.max(0, math.floor(sec))
	local h = math.floor(s / 3600)
	local m = math.floor((s % 3600) / 60)
	local seg = s % 60
	return string.format("%02d:%02d:%02d", h, m, seg)
end

local function isRobloxAssetId(val)
	return type(val) == "string" and string.match(val, "^rbxassetid://%d+$") ~= nil
end

--------------------------------------------------------------------
-- Detección: cristal verdadero vs cristal falso (solo marca el verdadero)
--------------------------------------------------------------------
local markedTrueGlass = {}

local function clearTrueMarks()
	for part, info in pairs(markedTrueGlass) do
		if info.hl and info.hl.Parent then
			pcall(function() info.hl:Destroy() end)
		end
		if part and part.Parent and info.origColor then
			pcall(function() part.Color = info.origColor end)
		end
	end
	table.clear(markedTrueGlass)
end

local function markTrueGlass(part)
	if not part or not part:IsA("BasePart") or markedTrueGlass[part] then return end
	local origColor = part.Color

	local hl = Instance.new("Highlight")
	hl.Name = "RodserTrueGlassHL"
	hl.Adornee = part
	hl.FillColor = CFG.TRUE_GLASS_COLOR
	hl.FillTransparency = 0.25
	hl.OutlineColor = Color3.fromRGB(220, 255, 230)
	hl.OutlineTransparency = 0
	hl.DepthMode = Enum.HighlightDepthMode.AlwaysOnTop
	hl.Parent = part

	pcall(function()
		part.Color = CFG.TRUE_GLASS_COLOR
	end)

	markedTrueGlass[part] = { hl = hl, origColor = origColor }
end

local function unmarkTrueGlass(part)
	local info = markedTrueGlass[part]
	if not info then return end
	if info.hl and info.hl.Parent then
		pcall(function() info.hl:Destroy() end)
	end
	if part and part.Parent and info.origColor then
		pcall(function() part.Color = info.origColor end)
	end
	markedTrueGlass[part] = nil
end

local function isFakeKeyword(str)
	local l = string.lower(str)
	return string.find(l, "fake") ~= nil
		or string.find(l, "false") ~= nil
		or string.find(l, "break") ~= nil
		or string.find(l, "trap") ~= nil
		or string.find(l, "wrong") ~= nil
		or string.find(l, "bad") ~= nil
		or string.find(l, "kill") ~= nil
		or string.find(l, "fall") ~= nil
end

local function isTrueKeyword(str)
	local l = string.lower(str)
	return string.find(l, "true") ~= nil
		or string.find(l, "real") ~= nil
		or string.find(l, "safe") ~= nil
		or string.find(l, "correct") ~= nil
		or string.find(l, "solid") ~= nil
end

local function isGlassCandidate(part)
	if not part:IsA("BasePart") then return false end
	if part.Transparency >= 0.95 then return false end
	local sz = part.Size
	if sz.Y > 4 or sz.X < 2.5 or sz.Z < 2.5 or sz.X > 35 or sz.Z > 35 then
		return false
	end
	local pathLower = string.lower(part:GetFullName())
	local matOk = (part.Material == Enum.Material.Glass or part.Material == Enum.Material.SmoothPlastic or part.Material == Enum.Material.Neon or part.Material == Enum.Material.ForceField)
	local nameOk = string.find(pathLower, "glass") ~= nil
		or string.find(pathLower, "cristal") ~= nil
		or string.find(pathLower, "bridge") ~= nil
		or string.find(pathLower, "puente") ~= nil
		or string.find(pathLower, "tile") ~= nil
		or string.find(pathLower, "panel") ~= nil
		or string.find(pathLower, "step") ~= nil
	return matOk or nameOk
end

local function classifyCrystal(part)
	for _, obj in ipairs({ part, part.Parent }) do
		if obj then
			for attrName, attrVal in pairs(obj:GetAttributes()) do
				local aLow = string.lower(attrName)
				if attrVal == true and (string.find(aLow, "fake") or string.find(aLow, "false") or string.find(aLow, "break") or string.find(aLow, "trap") or string.find(aLow, "wrong")) then
					return "fake"
				end
				if attrVal == false and (string.find(aLow, "true") or string.find(aLow, "real") or string.find(aLow, "safe") or string.find(aLow, "solid") or string.find(aLow, "correct")) then
					return "fake"
				end
				if attrVal == true and (string.find(aLow, "true") or string.find(aLow, "real") or string.find(aLow, "safe") or string.find(aLow, "solid") or string.find(aLow, "correct")) then
					return "true"
				end
				if attrVal == false and (string.find(aLow, "fake") or string.find(aLow, "false") or string.find(aLow, "break") or string.find(aLow, "trap")) then
					return "true"
				end
			end
		end
	end

	if part.CanCollide == false then
		return "fake"
	end

	local nameA = part.Name
	local nameB = part.Parent and part.Parent.Name or ""
	if isFakeKeyword(nameA) or isFakeKeyword(nameB) then
		return "fake"
	end
	if isTrueKeyword(nameA) or isTrueKeyword(nameB) then
		return "true"
	end

	return "unknown"
end

local function hasTrapTrigger(part)
	if part:FindFirstChildOfClass("TouchTransmitter") then
		return true
	end
	for _, d in ipairs(part:GetDescendants()) do
		if d:IsA("TouchTransmitter") or d:IsA("Script") or d:IsA("LocalScript") then
			return true
		end
	end
	return false
end

local function scanTrueCrystals()
	if not state.unlocked or remoteLocked or remotePaused or not state.detectorOn then
		clearTrueMarks()
		return
	end

	local trueSet = {}
	local unknownCrystals = {}

	for _, desc in ipairs(workspace:GetDescendants()) do
		if isGlassCandidate(desc) then
			local status = classifyCrystal(desc)
			if status == "true" then
				trueSet[desc] = true
			elseif status == "unknown" then
				table.insert(unknownCrystals, desc)
			end
		end
	end

	local visited = {}
	for i = 1, #unknownCrystals do
		local a = unknownCrystals[i]
		if not visited[a] then
			local rowGroup = { a }
			for j = i + 1, #unknownCrystals do
				local b = unknownCrystals[j]
				if not visited[b] then
					local dy = math.abs(a.Position.Y - b.Position.Y)
					local horizDist = (Vector2.new(a.Position.X, a.Position.Z) - Vector2.new(b.Position.X, b.Position.Z)).Magnitude
					if dy <= 1.2 and horizDist >= 3 and horizDist <= 28 then
						table.insert(rowGroup, b)
					end
				end
			end

			if #rowGroup >= 2 and #rowGroup <= 4 then
				local fakeSide = {}
				local trueSide = {}
				for _, tile in ipairs(rowGroup) do
					visited[tile] = true
					if hasTrapTrigger(tile) then
						table.insert(fakeSide, tile)
					else
						table.insert(trueSide, tile)
					end
				end
				if #fakeSide >= 1 and #trueSide >= 1 then
					for _, realTile in ipairs(trueSide) do
						trueSet[realTile] = true
					end
				end
			end
		end
	end

	for part, _ in pairs(markedTrueGlass) do
		if not part or not part.Parent or not trueSet[part] then
			unmarkTrueGlass(part)
		end
	end

	for realPart, _ in pairs(trueSet) do
		markTrueGlass(realPart)
	end
end

--------------------------------------------------------------------
-- Interfaz (Arrastrable + Minimizable + Ícono al activar + Timer)
--------------------------------------------------------------------
local oldGui = uiParent:FindFirstChild("RodserTrueGlassGui")
if oldGui then pcall(function() oldGui:Destroy() end) end

local gui = Instance.new("ScreenGui")
gui.Name = "RodserTrueGlassGui"
gui.ResetOnSpawn = false
gui.IgnoreGuiInset = true
gui.DisplayOrder = 2147483647
gui.ZIndexBehavior = Enum.ZIndexBehavior.Sibling
gui.Parent = uiParent

local function clampPos(frameObj, x, y)
	local scr = gui.AbsoluteSize
	local sw = (scr.X > 0) and scr.X or 800
	local sh = (scr.Y > 0) and scr.Y or 600
	local w = frameObj.AbsoluteSize.X > 0 and frameObj.AbsoluteSize.X or frameObj.Size.X.Offset
	local h = frameObj.AbsoluteSize.Y > 0 and frameObj.AbsoluteSize.Y or frameObj.Size.Y.Offset
	return math.clamp(x, 6, math.max(6, sw - w - 6)),
	       math.clamp(y, 6, math.max(6, sh - h - 6))
end

local bubble = Instance.new("ImageButton")
bubble.Name = "GlassStairBubble"
bubble.Size = UDim2.fromOffset(54, 54)
bubble.Position = UDim2.fromOffset(24, 90)
bubble.BackgroundColor3 = UI.CARD_BG
bubble.ScaleType = Enum.ScaleType.Crop
bubble.Text = ""
bubble.Active = true
bubble.Visible = false
bubble.ZIndex = 30
bubble.Parent = gui
Instance.new("UICorner", bubble).CornerRadius = UDim.new(1, 0)

local bStroke = Instance.new("UIStroke")
bStroke.Color = UI.ON_COLOR
bStroke.Thickness = 2
bStroke.Parent = bubble

local bubbleIconLbl = Instance.new("TextLabel")
bubbleIconLbl.Size = UDim2.fromScale(1, 1)
bubbleIconLbl.BackgroundTransparency = 1
bubbleIconLbl.Text = CFG.IconOffText
bubbleIconLbl.Font = Enum.Font.GothamBold
bubbleIconLbl.TextSize = 22
bubbleIconLbl.TextColor3 = UI.TEXT_MAIN
bubbleIconLbl.ZIndex = 31
bubbleIconLbl.Parent = bubble

local panel = Instance.new("Frame")
panel.Name = "MainPanel"
panel.Size = UDim2.fromOffset(252, 166)
panel.Position = UDim2.fromOffset(24, 90)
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
timerLabel.Text = "Tiempo: 00:00:00 · @" .. tostring(player.Name)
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
passBox.Position = UDim2.fromOffset(0, 6)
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
enterBtn.Position = UDim2.fromOffset(0, 46)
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

local detectorBtn = Instance.new("TextButton")
detectorBtn.Size = UDim2.new(1, 0, 0, 42)
detectorBtn.Position = UDim2.fromOffset(0, 4)
detectorBtn.BackgroundColor3 = UI.ON_COLOR
detectorBtn.Text = "🪟 CRISTAL VERDADERO: ON"
detectorBtn.Font = Enum.Font.GothamBold
detectorBtn.TextSize = 12
detectorBtn.TextColor3 = UI.TEXT_MAIN
detectorBtn.ZIndex = 22
detectorBtn.Parent = ctrlFrame
Instance.new("UICorner", detectorBtn).CornerRadius = UDim.new(0, 8)

local rescanBtn = Instance.new("TextButton")
rescanBtn.Size = UDim2.new(1, 0, 0, 34)
rescanBtn.Position = UDim2.fromOffset(0, 52)
rescanBtn.BackgroundColor3 = UI.BTN_BG
rescanBtn.Text = "🔄 Actualizar cristales"
rescanBtn.Font = Enum.Font.GothamBold
rescanBtn.TextSize = 11
rescanBtn.TextColor3 = UI.TEXT_MAIN
rescanBtn.ZIndex = 22
rescanBtn.Parent = ctrlFrame
Instance.new("UICorner", rescanBtn).CornerRadius = UDim.new(0, 8)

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

local function refreshDetectorUI()
	local active = state.detectorOn
	local assetId = active and CFG.IconOnAssetId or CFG.IconOffAssetId
	local iconText = active and CFG.IconOnText or CFG.IconOffText
	local useAsset = isRobloxAssetId(assetId)

	bubble.Image = useAsset and assetId or ""
	bubbleIconLbl.Visible = not useAsset
	bubbleIconLbl.Text = iconText

	detectorBtn.Text = active and (iconText .. " CRISTAL VERDADERO: ON") or (iconText .. " CRISTAL VERDADERO: OFF")
	detectorBtn.BackgroundColor3 = active and UI.ON_COLOR or UI.OFF_COLOR
	bStroke.Color = active and UI.ON_COLOR or UI.ACCENT
end

local function activateSession(passUsed)
	state.unlocked = true
	if not session.startTime then
		session.startTime = nowUnix()
	end
	if passUsed and passUsed ~= "" then
		session.passwordUsed = passUsed
	elseif session.passwordUsed == "" then
		session.passwordUsed = CFG.PASSWORD
	end
	session.unlocked = true
	session.username = player.Name
	saveSession(session)
	lockFrame.Visible = false
	ctrlFrame.Visible = true
	refreshDetectorUI()
	pcall(scanTrueCrystals)
end

if state.unlocked then
	activateSession(session.passwordUsed)
else
	refreshDetectorUI()
end

pcall(function() task.spawn(syncRemoteControl) end)

enterBtn.Activated:Connect(function()
	pcall(syncRemoteControl)
	if remoteLocked then
		passBox.Text = ""
		passBox.PlaceholderText = "Script apagado"
		return
	end
	local typed = string.gsub(passBox.Text or "", "^%s*(.-)%s*$", "%1")
	if typed == CFG.PASSWORD then
		if session.passwordUsed ~= "" and session.passwordUsed ~= typed then
			session.startTime = nowUnix()
		else
			session.startTime = session.startTime or nowUnix()
		end
		activateSession(typed)
	else
		passBox.Text = ""
		passBox.PlaceholderText = "Clave incorrecta"
	end
end)

detectorBtn.Activated:Connect(function()
	if not state.unlocked or remoteLocked or remotePaused then return end
	state.detectorOn = not state.detectorOn
	refreshDetectorUI()
	if state.detectorOn then
		pcall(scanTrueCrystals)
	else
		clearTrueMarks()
	end
end)

rescanBtn.Activated:Connect(function()
	if not state.unlocked or remoteLocked or remotePaused then return end
	clearTrueMarks()
	pcall(scanTrueCrystals)
end)

task.spawn(function()
	while gui and gui.Parent do
		local who = player.Name
		if state.unlocked and session.startTime then
			timerLabel.Text = "Tiempo: " .. formatElapsed(nowUnix() - session.startTime) .. " · @" .. tostring(who)
		else
			timerLabel.Text = "Tiempo: 00:00:00 · @" .. tostring(who)
		end
		if state.unlocked and state.detectorOn then
			pcall(scanTrueCrystals)
		end
		task.wait(CFG.SCAN_INTERVAL)
	end
	clearTrueMarks()
end)

