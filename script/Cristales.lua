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
	SCAN_EVERY = 0.7,
}

local UI = {
	BG       = Color3.fromRGB(16, 20, 32),
	BAR      = Color3.fromRGB(26, 32, 50),
	BTN      = Color3.fromRGB(42, 50, 74),
	ACCENT   = Color3.fromRGB(0, 210, 255),
	ON_COL   = Color3.fromRGB(0, 195, 115),
	OFF_COL  = Color3.fromRGB(165, 52, 65),
	TEXT     = Color3.fromRGB(245, 248, 255),
	MUTED    = Color3.fromRGB(170, 180, 205),
}

local state = {
	active = true,
	minimized = false,
	startClock = os.clock(),
}

local function fmtTime(sec)
	local s = math.max(0, math.floor(sec))
	local h = math.floor(s / 3600)
	local m = math.floor((s % 3600) / 60)
	local seg = s % 60
	return string.format("%02d:%02d:%02d", h, m, seg)
end

--------------------------------------------------------------------
-- Detector de cristales verdaderos (solo marca el verdadero en verde)
--------------------------------------------------------------------
local marked = {}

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
end

local function addMark(part)
	if not part or not part:IsA("BasePart") or marked[part] then return end
	local origColor = part.Color
	local hl = Instance.new("Highlight")
	hl.Name = "RodserTrueCrystalHL"
	hl.Adornee = part
	hl.FillColor = CFG.TRUE_COLOR
	hl.FillTransparency = 0.25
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

local function hasFakeWord(s)
	local l = string.lower(s)
	return string.find(l, "fake") ~= nil
		or string.find(l, "false") ~= nil
		or string.find(l, "break") ~= nil
		or string.find(l, "trap") ~= nil
		or string.find(l, "wrong") ~= nil
		or string.find(l, "fall") ~= nil
		or string.find(l, "kill") ~= nil
end

local function hasTrueWord(s)
	local l = string.lower(s)
	return string.find(l, "true") ~= nil
		or string.find(l, "real") ~= nil
		or string.find(l, "safe") ~= nil
		or string.find(l, "correct") ~= nil
		or string.find(l, "solid") ~= nil
end

local function isCandidateGlass(part)
	if not part:IsA("BasePart") then return false end
	if part.Transparency >= 0.95 then return false end
	local sz = part.Size
	if sz.Y > 4 or sz.X < 2.5 or sz.Z < 2.5 or sz.X > 35 or sz.Z > 35 then
		return false
	end
	local matOk = (part.Material == Enum.Material.Glass or part.Material == Enum.Material.SmoothPlastic or part.Material == Enum.Material.Neon)
	local nameLower = string.lower(part.Name)
	local parentLower = string.lower(part.Parent and part.Parent.Name or "")
	local wordOk = string.find(nameLower, "glass") ~= nil
		or string.find(nameLower, "cristal") ~= nil
		or string.find(nameLower, "tile") ~= nil
		or string.find(nameLower, "panel") ~= nil
		or string.find(parentLower, "glass") ~= nil
		or string.find(parentLower, "cristal") ~= nil
		or string.find(parentLower, "bridge") ~= nil
		or string.find(parentLower, "puente") ~= nil
	return matOk or wordOk
end

local function hasTrigger(part)
	if part:FindFirstChildOfClass("TouchTransmitter") then return true end
	for _, d in ipairs(part:GetDescendants()) do
		if d:IsA("TouchTransmitter") or d:IsA("Script") or d:IsA("LocalScript") then
			return true
		end
	end
	return false
end

local function scanCrystals()
	if not state.active then
		clearMarks()
		return
	end

	local safeTargets = {}
	local unknowns = {}

	for _, desc in ipairs(workspace:GetDescendants()) do
		if isCandidateGlass(desc) then
			if desc.CanCollide == false or hasFakeWord(desc.Name) or hasFakeWord(desc.Parent and desc.Parent.Name or "") then
				-- Cristal falso: no se marca
			elseif hasTrueWord(desc.Name) or hasTrueWord(desc.Parent and desc.Parent.Name or "") then
				safeTargets[desc] = true
			else
				table.insert(unknowns, desc)
			end
		end
	end

	local checked = {}
	for i = 1, #unknowns do
		local a = unknowns[i]
		if not checked[a] then
			local row = { a }
			for j = i + 1, #unknowns do
				local b = unknowns[j]
				if not checked[b] then
					local dy = math.abs(a.Position.Y - b.Position.Y)
					local distXZ = (Vector2.new(a.Position.X, a.Position.Z) - Vector2.new(b.Position.X, b.Position.Z)).Magnitude
					if dy <= 1.2 and distXZ >= 3 and distXZ <= 28 then
						table.insert(row, b)
					end
				end
			end

			if #row >= 2 and #row <= 4 then
				local withTrig = {}
				local withoutTrig = {}
				for _, tile in ipairs(row) do
					checked[tile] = true
					if hasTrigger(tile) then
						table.insert(withTrig, tile)
					else
						table.insert(withoutTrig, tile)
					end
				end
				if #withTrig >= 1 and #withoutTrig >= 1 then
					for _, okTile in ipairs(withoutTrig) do
						safeTargets[okTile] = true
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

	for okPart, _ in pairs(safeTargets) do
		addMark(okPart)
	end
end

--------------------------------------------------------------------
-- Interfaz (Misma base que sí apareció en pantalla + Minimizar)
--------------------------------------------------------------------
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
panel.Size = UDim2.fromOffset(230, 126)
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
toggleBtn.Size = UDim2.new(1, -16, 0, 40)
toggleBtn.Position = UDim2.fromOffset(8, 36)
toggleBtn.BackgroundColor3 = UI.ON_COL
toggleBtn.TextColor3 = UI.TEXT
toggleBtn.Font = Enum.Font.GothamBold
toggleBtn.TextSize = 12
toggleBtn.Text = CFG.IconOnText .. " CRISTAL VERDADERO: ON"
toggleBtn.Parent = panel
Instance.new("UICorner", toggleBtn).CornerRadius = UDim.new(0, 8)

local refreshBtn = Instance.new("TextButton")
refreshBtn.Name = "RefreshBtn"
refreshBtn.Size = UDim2.new(1, -16, 0, 32)
refreshBtn.Position = UDim2.fromOffset(8, 84)
refreshBtn.BackgroundColor3 = UI.BTN
refreshBtn.TextColor3 = UI.TEXT
refreshBtn.Font = Enum.Font.GothamBold
refreshBtn.TextSize = 11
refreshBtn.Text = "🔄 Escanear puente"
refreshBtn.Parent = panel
Instance.new("UICorner", refreshBtn).CornerRadius = UDim.new(0, 8)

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
	toggleBtn.Text = state.active and (icon .. " CRISTAL VERDADERO: ON") or (icon .. " CRISTAL VERDADERO: OFF")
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
	refreshButtons()
	if state.active then
		pcall(scanCrystals)
	else
		clearMarks()
	end
end)

refreshBtn.Activated:Connect(function()
	clearMarks()
	pcall(scanCrystals)
end)

pcall(scanCrystals)

task.spawn(function()
	while sg and sg.Parent do
		userTimeLbl.Text = fmtTime(os.clock() - state.startClock) .. " · @" .. tostring(player.Name)
		if state.active then
			pcall(scanCrystals)
		end
		task.wait(CFG.SCAN_EVERY)
	end
	clearMarks()
end)

