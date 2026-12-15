local Players = game:GetService("Players")
local UIS = game:GetService("UserInputService")

local player = Players.LocalPlayer
if not player then return end

local parentGui = player:FindFirstChildOfClass("PlayerGui") or player:WaitForChild("PlayerGui", 8)
if not parentGui then return end

if parentGui:FindFirstChild("RodserGlassDetectorUI") then
	parentGui.RodserGlassDetectorUI:Destroy()
end

local CFG = {
	IconOffText = "🪜",
	IconOnText = "🪟",
	TRUE_COLOR = Color3.fromRGB(0, 255, 110),
	SCAN_EVERY = 0.35,
}

local UI = {
	BG       = Color3.fromRGB(16, 20, 32),
	BAR      = Color3.fromRGB(26, 32, 50),
	BTN      = Color3.fromRGB(42, 50, 74),
	ACCENT   = Color3.fromRGB(0, 210, 255),
	ON_COL   = Color3.fromRGB(0, 195, 115),
	OFF_COL  = Color3.fromRGB(165, 52, 65),
	TEXT     = Color3.fromRGB(245, 248, 255),
	MUTED    = Color3.fromRGB(185, 196, 220),
}

local state = {
	active = true,
	minimized = false,
	startClock = os.clock(),
	lastCount = 0,
	infoOpen = false,
	learnedColor = nil,
	learnedParent = nil,
	learnedName = nil,
}

local function fmtTime(sec)
	local s = math.max(0, math.floor(sec))
	local h = math.floor(s / 3600)
	local m = math.floor((s % 3600) / 60)
	local seg = s % 60
	return string.format("%02d:%02d:%02d", h, m, seg)
end

local marked = {}
local snapshot = {} -- [BasePart] = { color = Color3, trans = number, collide = boolean }
local lastSteppedPart = nil

local function clearMarks()
	for part, data in pairs(marked) do
		if data.hl and data.hl.Parent then
			pcall(function() data.hl:Destroy() end)
		end
		if part and part.Parent and data.origColor then
			pcall(function() part.Color = data.origColor end)
		end
	end
	table.clear(marked)
	state.lastCount = 0
end

local function addMark(part)
	if not part or not part:IsA("BasePart") or marked[part] then return end
	local origColor = (snapshot[part] and snapshot[part].color) or part.Color

	local hl = Instance.new("Highlight")
	hl.Name = "RodserTrueCrystalHL"
	hl.Adornee = part
	hl.FillColor = CFG.TRUE_COLOR
	hl.FillTransparency = 0.2
	hl.OutlineColor = Color3.fromRGB(220, 255, 230)
	hl.OutlineTransparency = 0
	hl.DepthMode = Enum.HighlightDepthMode.AlwaysOnTop
	hl.Parent = part

	pcall(function()
		part.Color = CFG.TRUE_COLOR
	end)

	marked[part] = { hl = hl, origColor = origColor }
end

local function removeMark(part)
	local data = marked[part]
	if not data then return end
	if data.hl and data.hl.Parent then
		pcall(function() data.hl:Destroy() end)
	end
	if part and part.Parent and data.origColor then
		pcall(function() part.Color = data.origColor end)
	end
	marked[part] = nil
end

local function isCharacterPart(part)
	local p = part
	while p and p ~= workspace do
		if p:IsA("Model") and p:FindFirstChildOfClass("Humanoid") then
			return true
		end
		p = p.Parent
	end
	return false
end

local function isBridgeTileCandidate(part)
	if not part:IsA("BasePart") then return false end
	if isCharacterPart(part) then return false end
	if part.Transparency >= 0.98 then return false end
	local nLow = string.lower(part.Name)
	local pLow = string.lower(part.Parent and part.Parent.Name or "")
	if string.find(nLow, "subfloor") or string.find(pLow, "subfloor") then
		return false
	end
	local sz = part.Size
	if sz.Y > 4 or sz.X < 2 or sz.Z < 2 or sz.X > 26 or sz.Z > 26 then
		return false
	end
	return true
end

local function getPartUnderFeet()
	local char = player.Character
	local root = char and char:FindFirstChild("HumanoidRootPart")
	if not root then return nil end

	local rayParams = RaycastParams.new()
	rayParams.FilterType = Enum.RaycastFilterType.Exclude
	rayParams.FilterDescendantsInstances = { char }

	local res = workspace:Raycast(root.Position, Vector3.new(0, -8, 0), rayParams)
	if res and res.Instance and res.Instance:IsA("BasePart") then
		if isBridgeTileCandidate(res.Instance) then
			return res.Instance
		end
	end
	return nil
end

local function colorsSimilar(c1, c2)
	if not c1 or not c2 then return false end
	return math.abs(c1.R - c2.R) < 0.04
		and math.abs(c1.G - c2.G) < 0.04
		and math.abs(c1.B - c2.B) < 0.04
end

local function captureSnapshotAndDetectChanges()
	local changedParts = {}
	local currentCandidates = {}

	for _, desc in ipairs(workspace:GetDescendants()) do
		if isBridgeTileCandidate(desc) then
			table.insert(currentCandidates, desc)
			local prev = snapshot[desc]
			local curColor = marked[desc] and marked[desc].origColor or desc.Color
			local curTrans = desc.Transparency
			local curCollide = desc.CanCollide

			if prev then
				local colorChanged = not colorsSimilar(prev.color, curColor)
				local transChanged = math.abs(prev.trans - curTrans) > 0.05
				local collideChanged = (prev.collide ~= curCollide)
				if colorChanged or transChanged or collideChanged then
					table.insert(changedParts, {
						part = desc,
						color = curColor,
						trans = curTrans,
						collide = curCollide,
					})
				end
			end

			snapshot[desc] = {
				color = curColor,
				trans = curTrans,
				collide = curCollide,
			}
		end
	end

	return currentCandidates, changedParts
end

local function learnFromSteppedTile(steppedPart, changedParts)
	if steppedPart then
		lastSteppedPart = steppedPart
		state.learnedParent = steppedPart.Parent and steppedPart.Parent.Name or nil
		state.learnedName = steppedPart.Name
		local baseCol = marked[steppedPart] and marked[steppedPart].origColor or steppedPart.Color
		state.learnedColor = baseCol
	end

	for _, item in ipairs(changedParts) do
		local p = item.part
		if p and p.CanCollide == true and p.Transparency < 0.9 then
			state.learnedColor = item.color
			state.learnedParent = p.Parent and p.Parent.Name or state.learnedParent
		end
	end
end

local function scanCrystals()
	if not state.active then
		clearMarks()
		return
	end

	local stepped = getPartUnderFeet()
	local candidates, changed = captureSnapshotAndDetectChanges()

	if stepped or #changed > 0 then
		learnFromSteppedTile(stepped, changed)
	end

	local safeTargets = {}

	-- 1) Si el juego cambió alguna pieza al pisar o si ya aprendimos el color/carpeta del cristal verdadero
	for _, part in ipairs(candidates) do
		if part.CanCollide == true and part.Transparency < 0.9 then
			local matchesLearnedColor = state.learnedColor and colorsSimilar(
				(marked[part] and marked[part].origColor) or part.Color,
				state.learnedColor
			)
			local matchesLearnedGroup = (state.learnedParent and part.Parent and part.Parent.Name == state.learnedParent)
				and (state.learnedName and part.Name == state.learnedName)

			if matchesLearnedColor or matchesLearnedGroup then
				safeTargets[part] = true
			end
		end
	end

	-- 2) Si pisaste un cristal verdadero y no hay coincidencia global, marca los compañeros de fila con colisión
	if stepped and stepped.CanCollide == true then
		safeTargets[stepped] = true
		for _, part in ipairs(candidates) do
			if part.CanCollide == true and part.Transparency < 0.9 then
				local dy = math.abs(part.Position.Y - stepped.Position.Y)
				local distXZ = (Vector2.new(part.Position.X, part.Position.Z) - Vector2.new(stepped.Position.X, stepped.Position.Z)).Magnitude
				if dy <= 1.2 and distXZ >= 2.5 and distXZ <= 28 then
					local sameParent = (part.Parent == stepped.Parent)
					local sameName = (part.Name == stepped.Name)
					if sameParent or sameName then
						safeTargets[part] = true
					end
				end
			end
		end
	end

	for part, _ in pairs(marked) do
		if not part or not part.Parent or not safeTargets[part] then
			removeMark(part)
		end
	end

	local count = 0
	for okPart, _ in pairs(safeTargets) do
		addMark(okPart)
		count += 1
	end
	state.lastCount = count
end

local function getStatusSummary()
	local pName = state.learnedParent or "ninguno"
	local nName = state.learnedName or "ninguno"
	local sName = lastSteppedPart and lastSteppedPart.Name or "ninguno"
	return string.format("Pisado: %s\nAprendido: %s [%s]\nMarcados: %d",
		sName, nName, pName, state.lastCount)
end

local sg = Instance.new("ScreenGui")
sg.Name = "RodserGlassDetectorUI"
sg.ResetOnSpawn = false
sg.IgnoreGuiInset = true
sg.DisplayOrder = 999999
sg.Parent = parentGui

local function clampToScreen(obj, x, y)
	local scr = sg.AbsoluteSize
	local sw = scr.X > 0 and scr.X or 800
	local sh = scr.Y > 0 and scr.Y or 600
	local w = obj.AbsoluteSize.X > 0 and obj.AbsoluteSize.X or obj.Size.X.Offset
	local h = obj.AbsoluteSize.Y > 0 and obj.AbsoluteSize.Y or obj.Size.Y.Offset
	return math.clamp(x, 6, math.max(6, sw - w - 6)),
	       math.clamp(y, 6, math.max(6, sh - h - 6))
end

local bubble = Instance.new("TextButton")
bubble.Name = "MiniBubble"
bubble.Size = UDim2.fromOffset(54, 54)
bubble.Position = UDim2.fromOffset(30, 100)
bubble.BackgroundColor3 = UI.ON_COL
bubble.TextColor3 = UI.TEXT
bubble.Font = Enum.Font.GothamBold
bubble.TextSize = 22
bubble.Text = CFG.IconOnText
bubble.Visible = false
bubble.Parent = sg
Instance.new("UICorner", bubble).CornerRadius = UDim.new(1, 0)

local panel = Instance.new("Frame")
panel.Name = "MainBox"
panel.Size = UDim2.fromOffset(252, 162)
panel.Position = UDim2.fromOffset(30, 100)
panel.BackgroundColor3 = UI.BG
panel.BorderSizePixel = 0
panel.Active = true
panel.Parent = sg
Instance.new("UICorner", panel).CornerRadius = UDim.new(0, 12)
local stroke = Instance.new("UIStroke")
stroke.Color = UI.ACCENT
stroke.Thickness = 1.5
stroke.Parent = panel

local topBar = Instance.new("Frame")
topBar.Name = "TopBar"
topBar.Size = UDim2.new(1, 0, 0, 28)
topBar.BackgroundColor3 = UI.BAR
topBar.BorderSizePixel = 0
topBar.Active = true
topBar.Parent = panel
Instance.new("UICorner", topBar).CornerRadius = UDim.new(0, 12)

local userTimeLbl = Instance.new("TextLabel")
userTimeLbl.Size = UDim2.new(1, -38, 1, 0)
userTimeLbl.Position = UDim2.fromOffset(8, 0)
userTimeLbl.BackgroundTransparency = 1
userTimeLbl.TextColor3 = UI.ACCENT
userTimeLbl.Font = Enum.Font.GothamBold
userTimeLbl.TextSize = 10
userTimeLbl.TextXAlignment = Enum.TextXAlignment.Left
userTimeLbl.Text = "00:00:00 · @" .. tostring(player.Name)
userTimeLbl.Parent = topBar

local minBtn = Instance.new("TextButton")
minBtn.Name = "MinBtn"
minBtn.Size = UDim2.fromOffset(24, 20)
minBtn.Position = UDim2.new(1, -28, 0.5, -10)
minBtn.BackgroundColor3 = UI.BTN
minBtn.TextColor3 = UI.TEXT
minBtn.Font = Enum.Font.GothamBold
minBtn.TextSize = 14
minBtn.Text = "–"
minBtn.Parent = topBar
Instance.new("UICorner", minBtn).CornerRadius = UDim.new(0, 6)

local toggleBtn = Instance.new("TextButton")
toggleBtn.Name = "ToggleBtn"
toggleBtn.Size = UDim2.new(1, -16, 0, 38)
toggleBtn.Position = UDim2.fromOffset(8, 35)
toggleBtn.BackgroundColor3 = UI.ON_COL
toggleBtn.TextColor3 = UI.TEXT
toggleBtn.Font = Enum.Font.GothamBold
toggleBtn.TextSize = 11
toggleBtn.Text = CFG.IconOnText .. " VERDADEROS: ON (0)"
toggleBtn.Parent = panel
Instance.new("UICorner", toggleBtn).CornerRadius = UDim.new(0, 8)

local refreshBtn = Instance.new("TextButton")
refreshBtn.Name = "RefreshBtn"
refreshBtn.Size = UDim2.new(1, -16, 0, 32)
refreshBtn.Position = UDim2.fromOffset(8, 79)
refreshBtn.BackgroundColor3 = UI.BTN
refreshBtn.TextColor3 = UI.TEXT
refreshBtn.Font = Enum.Font.GothamBold
refreshBtn.TextSize = 11
refreshBtn.Text = "🔄 Reiniciar pista"
refreshBtn.Parent = panel
Instance.new("UICorner", refreshBtn).CornerRadius = UDim.new(0, 8)

local infoBtn = Instance.new("TextButton")
infoBtn.Name = "InfoBtn"
infoBtn.Size = UDim2.new(1, -16, 0, 30)
infoBtn.Position = UDim2.fromOffset(8, 117)
infoBtn.BackgroundColor3 = UI.BAR
infoBtn.TextColor3 = UI.ACCENT
infoBtn.Font = Enum.Font.GothamBold
infoBtn.TextSize = 10
infoBtn.Text = "🔍 Ver señales aquí"
infoBtn.Parent = panel
Instance.new("UICorner", infoBtn).CornerRadius = UDim.new(0, 8)

local infoBox = Instance.new("TextLabel")
infoBox.Name = "InfoBox"
infoBox.Size = UDim2.new(1, 0, 0, 66)
infoBox.Position = UDim2.new(0, 0, 1, 6)
infoBox.BackgroundColor3 = UI.BG
infoBox.TextColor3 = UI.MUTED
infoBox.Font = Enum.Font.GothamMedium
infoBox.TextSize = 9
infoBox.TextWrapped = true
infoBox.TextXAlignment = Enum.TextXAlignment.Left
infoBox.TextYAlignment = Enum.TextYAlignment.Top
infoBox.Visible = false
infoBox.Text = ""
infoBox.Parent = panel
Instance.new("UICorner", infoBox).CornerRadius = UDim.new(0, 10)
local ibStroke = Instance.new("UIStroke")
ibStroke.Color = UI.ACCENT
ibStroke.Thickness = 1
ibStroke.Parent = infoBox

local function setMini(yes)
	state.minimized = yes
	if yes then
		local bx, by = clampToScreen(bubble, panel.AbsolutePosition.X, panel.AbsolutePosition.Y)
		bubble.Position = UDim2.fromOffset(bx, by)
		panel.Visible = false
		bubble.Visible = true
	else
		local px, py = clampToScreen(panel, bubble.AbsolutePosition.X, bubble.AbsolutePosition.Y)
		panel.Position = UDim2.fromOffset(px, py)
		bubble.Visible = false
		panel.Visible = true
	end
end

local function refreshButtons()
	local icon = state.active and CFG.IconOnText or CFG.IconOffText
	toggleBtn.Text = state.active
		and (icon .. " VERDADEROS: ON (" .. tostring(state.lastCount) .. ")")
		or (icon .. " VERDADEROS: OFF")
	toggleBtn.BackgroundColor3 = state.active and UI.ON_COL or UI.OFF_COL
	bubble.Text = icon
	bubble.BackgroundColor3 = state.active and UI.ON_COL or UI.BTN
end

local draggingPanel, draggingBubble = false, false
local movedBubble = false
local dragStart, startPos

topBar.InputBegan:Connect(function(inp)
	if inp.UserInputType == Enum.UserInputType.MouseButton1 or inp.UserInputType == Enum.UserInputType.Touch then
		local pt = Vector2.new(inp.Position.X, inp.Position.Y)
		local mPos = minBtn.AbsolutePosition
		local mSize = minBtn.AbsoluteSize
		if pt.X >= mPos.X and pt.X <= mPos.X + mSize.X and pt.Y >= mPos.Y and pt.Y <= mPos.Y + mSize.Y then
			return
		end
		draggingPanel = true
		draggingBubble = false
		dragStart = inp.Position
		startPos = panel.Position
	end
end)

bubble.InputBegan:Connect(function(inp)
	if inp.UserInputType == Enum.UserInputType.MouseButton1 or inp.UserInputType == Enum.UserInputType.Touch then
		draggingBubble = true
		draggingPanel = false
		movedBubble = false
		dragStart = inp.Position
		startPos = bubble.Position
	end
end)

UIS.InputEnded:Connect(function(inp)
	if inp.UserInputType == Enum.UserInputType.MouseButton1 or inp.UserInputType == Enum.UserInputType.Touch then
		if draggingBubble and not movedBubble then
			setMini(false)
		end
		draggingPanel = false
		draggingBubble = false
	end
end)

UIS.InputChanged:Connect(function(inp)
	if inp.UserInputType == Enum.UserInputType.MouseMovement or inp.UserInputType == Enum.UserInputType.Touch then
		if draggingPanel then
			local d = inp.Position - dragStart
			local nx, ny = clampToScreen(panel, startPos.X.Offset + d.X, startPos.Y.Offset + d.Y)
			panel.Position = UDim2.fromOffset(nx, ny)
		elseif draggingBubble then
			local d = inp.Position - dragStart
			if d.Magnitude > 6 then
				movedBubble = true
			end
			local nx, ny = clampToScreen(bubble, startPos.X.Offset + d.X, startPos.Y.Offset + d.Y)
			bubble.Position = UDim2.fromOffset(nx, ny)
		end
	end
end)

minBtn.Activated:Connect(function()
	setMini(true)
end)

toggleBtn.Activated:Connect(function()
	state.active = not state.active
	if state.active then
		pcall(scanCrystals)
	else
		clearMarks()
	end
	refreshButtons()
end)

refreshBtn.Activated:Connect(function()
	clearMarks()
	table.clear(snapshot)
	state.learnedColor = nil
	state.learnedParent = nil
	state.learnedName = nil
	lastSteppedPart = nil
	pcall(scanCrystals)
	refreshButtons()
end)

infoBtn.Activated:Connect(function()
	state.infoOpen = not state.infoOpen
	if state.infoOpen then
		infoBox.Text = getStatusSummary()
		infoBox.Visible = true
	else
		infoBox.Visible = false
	end
end)

pcall(captureSnapshotAndDetectChanges)
refreshButtons()

task.spawn(function()
	while sg and sg.Parent do
		userTimeLbl.Text = fmtTime(os.clock() - state.startClock) .. " · @" .. tostring(player.Name)
		if state.active then
			pcall(scanCrystals)
			refreshButtons()
		end
		if state.infoOpen and infoBox.Visible then
			infoBox.Text = getStatusSummary()
		end
		task.wait(CFG.SCAN_EVERY)
	end
	clearMarks()
end)

