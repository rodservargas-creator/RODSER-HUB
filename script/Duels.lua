local Players = game:GetService("Players")
local RunService = game:GetService("RunService")
local UserInputService = game:GetService("UserInputService")
local Workspace = game:GetService("Workspace")
local HttpService = game:GetService("HttpService")

local lp = Players.LocalPlayer or Players.PlayerAdded:Wait()

local Cfg = {
	Password = "DeGoBooM",
	ControlUrl = "https://raw.githubusercontent.com/rodservargas-creator/RODSER-HUB/main/script/control.json",
	Smooth = 0.25,
	MaxDist = 1200,
	BodyOffsetY = -0.35,
	Icon = "🔪"
}

local locked, paused, aimOn, unlocked, menuOpen = false, false, false, false, true
local aimMode = "Head"

local function syncCtrl()
	if Cfg.ControlUrl == "" then return end
	local ok, raw = pcall(function()
		local sep = string.find(Cfg.ControlUrl, "?") and "&" or "?"
		return game:HttpGet(Cfg.ControlUrl .. sep .. "t=" .. tostring(os.time()))
	end)
	if ok and type(raw) == "string" and raw ~= "" then
		local dOk, data = pcall(function() return HttpService:JSONDecode(raw) end)
		if dOk and type(data) == "table" then
			if type(data.public_key) == "string" and data.public_key ~= "" then Cfg.Password = data.public_key end
			locked = (data.locked == true)
			paused = (data.paused == true)
		end
	end
end
pcall(function() task.spawn(syncCtrl) end)

local function getParentGui()
	if type(gethui) == "function" then
		local ok, h = pcall(gethui)
		if ok and h then return h end
	end
	local okC, cg = pcall(function() return game:GetService("CoreGui") end)
	if okC and cg then
		local f = Instance.new("Folder")
		if pcall(function() f.Parent = cg; f:Destroy() end) then return cg end
	end
	return lp:WaitForChild("PlayerGui", 10)
end

local parentGui = getParentGui()
if not parentGui then return end
pcall(function() local old = parentGui:FindFirstChild("RodserAimGui"); if old then old:Destroy() end end)

local sg = Instance.new("ScreenGui")
sg.Name = "RodserAimGui"
sg.ResetOnSpawn = false
sg.IgnoreGuiInset = true
sg.Parent = parentGui

local box = Instance.new("Frame")
box.BackgroundTransparency = 1
box.Visible = false
box.Parent = sg
local boxStroke = Instance.new("UIStroke")
boxStroke.Color = Color3.fromRGB(94, 161, 255)
boxStroke.Thickness = 2
boxStroke.Parent = box

local line = Instance.new("Frame")
line.BackgroundColor3 = Color3.fromRGB(94, 161, 255)
line.BorderSizePixel = 0
line.AnchorPoint = Vector2.new(0.5, 0.5)
line.Visible = false
line.Parent = sg

local bubble = Instance.new("TextButton")
bubble.Size = UDim2.new(0, 50, 0, 50)
bubble.Position = UDim2.new(0.08, 0, 0.45, 0)
bubble.BackgroundColor3 = Color3.fromRGB(22, 30, 44)
bubble.Text = Cfg.Icon
bubble.TextColor3 = Color3.fromRGB(255, 255, 255)
bubble.TextSize = 22
bubble.Font = Enum.Font.GothamBold
bubble.Active = true
bubble.Parent = sg
Instance.new("UICorner", bubble).CornerRadius = UDim.new(1, 0)
local bStroke = Instance.new("UIStroke")
bStroke.Color = Color3.fromRGB(94, 161, 255)
bStroke.Thickness = 2
bStroke.Parent = bubble

local panel = Instance.new("Frame")
panel.Size = UDim2.new(0, 220, 0, 146)
panel.Position = UDim2.new(0.5, -110, 0.2, 0)
panel.BackgroundColor3 = Color3.fromRGB(16, 20, 28)
panel.BorderSizePixel = 0
panel.Active = true
panel.Visible = menuOpen
panel.Parent = sg
Instance.new("UICorner", panel).CornerRadius = UDim.new(0, 14)

local grab = Instance.new("Frame")
grab.Size = UDim2.new(1, 0, 0, 26)
grab.BackgroundTransparency = 1
grab.Parent = panel

local bar = Instance.new("Frame")
bar.Size = UDim2.new(0, 44, 0, 5)
bar.Position = UDim2.new(0.5, -22, 0.5, -2)
bar.BackgroundColor3 = Color3.fromRGB(160, 175, 195)
bar.BorderSizePixel = 0
bar.Parent = grab
Instance.new("UICorner", bar).CornerRadius = UDim.new(1, 0)

local function makeDraggable(handle, target, allowClickToggle)
	local dragging, moved, dInput = false, false, nil
	local dStart, sPos = Vector3.new(0, 0, 0), UDim2.new()
	handle.InputBegan:Connect(function(inp)
		if inp.UserInputType == Enum.UserInputType.MouseButton1 or inp.UserInputType == Enum.UserInputType.Touch then
			dragging, moved, dStart, sPos, dInput = true, false, inp.Position, target.Position, inp
			inp.Changed:Connect(function()
				if inp.UserInputState == Enum.UserInputState.End then
					dragging = false
					if allowClickToggle and not moved then
						menuOpen = not menuOpen
						panel.Visible = menuOpen
					end
				end
			end)
		end
	end)
	handle.InputChanged:Connect(function(inp)
		if inp.UserInputType == Enum.UserInputType.MouseMovement or inp.UserInputType == Enum.UserInputType.Touch then
			dInput = inp
		end
	end)
	UserInputService.InputChanged:Connect(function(inp)
		if dragging and inp == dInput then
			local delta = inp.Position - dStart
			if delta.Magnitude > 6 then moved = true end
			target.Position = UDim2.new(sPos.X.Scale, sPos.X.Offset + delta.X, sPos.Y.Scale, sPos.Y.Offset + delta.Y)
		end
	end)
end

makeDraggable(grab, panel, false)
makeDraggable(bubble, bubble, true)

local lockF = Instance.new("Frame")
lockF.Size = UDim2.new(1, -24, 1, -34)
lockF.Position = UDim2.new(0, 12, 0, 28)
lockF.BackgroundTransparency = 1
lockF.Parent = panel

local passBox = Instance.new("TextBox")
passBox.Size = UDim2.new(1, 0, 0, 34)
passBox.Position = UDim2.new(0, 0, 0, 4)
passBox.BackgroundColor3 = Color3.fromRGB(28, 36, 50)
passBox.TextColor3 = Color3.fromRGB(245, 248, 255)
passBox.PlaceholderText = "Contraseña..."
passBox.Text = ""
passBox.ClearTextOnFocus = false
passBox.TextSize = 14
passBox.Font = Enum.Font.GothamMedium
passBox.Parent = lockF
Instance.new("UICorner", passBox).CornerRadius = UDim.new(0, 8)

local enterBtn = Instance.new("TextButton")
enterBtn.Size = UDim2.new(1, 0, 0, 32)
enterBtn.Position = UDim2.new(0, 0, 0, 46)
enterBtn.BackgroundColor3 = Color3.fromRGB(45, 110, 220)
enterBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
enterBtn.Text = "Entrar"
enterBtn.TextSize = 13
enterBtn.Font = Enum.Font.GothamBold
enterBtn.Parent = lockF
Instance.new("UICorner", enterBtn).CornerRadius = UDim.new(0, 8)

local ctrlF = Instance.new("Frame")
ctrlF.Size = UDim2.new(1, -24, 1, -34)
ctrlF.Position = UDim2.new(0, 12, 0, 28)
ctrlF.BackgroundTransparency = 1
ctrlF.Visible = false
ctrlF.Parent = panel

local aimBtn = Instance.new("TextButton")
aimBtn.Size = UDim2.new(1, 0, 0, 42)
aimBtn.BackgroundColor3 = Color3.fromRGB(36, 44, 58)
aimBtn.TextColor3 = Color3.fromRGB(240, 245, 255)
aimBtn.Text = "AUTOAPUNTADO: OFF"
aimBtn.TextSize = 13
aimBtn.Font = Enum.Font.GothamBold
aimBtn.Parent = ctrlF
Instance.new("UICorner", aimBtn).CornerRadius = UDim.new(0, 10)

local headBtn = Instance.new("TextButton")
headBtn.Size = UDim2.new(0.48, 0, 0, 34)
headBtn.Position = UDim2.new(0, 0, 0, 50)
headBtn.BackgroundColor3 = Color3.fromRGB(45, 110, 220)
headBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
headBtn.Text = "Cabeza"
headBtn.TextSize = 13
headBtn.Font = Enum.Font.GothamBold
headBtn.Parent = ctrlF
Instance.new("UICorner", headBtn).CornerRadius = UDim.new(0, 8)

local bodyBtn = Instance.new("TextButton")
bodyBtn.Size = UDim2.new(0.48, 0, 0, 34)
bodyBtn.Position = UDim2.new(0.52, 0, 0, 50)
bodyBtn.BackgroundColor3 = Color3.fromRGB(28, 36, 50)
bodyBtn.TextColor3 = Color3.fromRGB(210, 220, 235)
bodyBtn.Text = "Cuerpo"
bodyBtn.TextSize = 13
bodyBtn.Font = Enum.Font.GothamBold
bodyBtn.Parent = ctrlF
Instance.new("UICorner", bodyBtn).CornerRadius = UDim.new(0, 8)

local function paintModes()
	local isH = (aimMode == "Head")
	headBtn.BackgroundColor3 = isH and Color3.fromRGB(45, 110, 220) or Color3.fromRGB(28, 36, 50)
	bodyBtn.BackgroundColor3 = (not isH) and Color3.fromRGB(45, 110, 220) or Color3.fromRGB(28, 36, 50)
end

local function setAim(v)
	if not unlocked then return end
	if locked or paused then
		aimOn = false
		aimBtn.Text = locked and "BLOQUEADO" or "PAUSADO"
		aimBtn.BackgroundColor3 = Color3.fromRGB(160, 45, 45)
		box.Visible, line.Visible = false, false
		return
	end
	aimOn = v
	aimBtn.Text = aimOn and "AUTOAPUNTADO: ON" or "AUTOAPUNTADO: OFF"
	aimBtn.BackgroundColor3 = aimOn and Color3.fromRGB(34, 150, 90) or Color3.fromRGB(36, 44, 58)
	bStroke.Color = aimOn and Color3.fromRGB(52, 211, 153) or Color3.fromRGB(94, 161, 255)
	if not aimOn then box.Visible, line.Visible = false, false end
end

headBtn.MouseButton1Click:Connect(function() aimMode = "Head"; paintModes() end)
bodyBtn.MouseButton1Click:Connect(function() aimMode = "Body"; paintModes() end)
aimBtn.MouseButton1Click:Connect(function() setAim(not aimOn) end)

enterBtn.MouseButton1Click:Connect(function()
	pcall(syncCtrl)
	if locked then
		passBox.Text = ""
		passBox.PlaceholderText = "Script apagado"
		return
	end
	if passBox.Text == Cfg.Password then
		unlocked = true
		lockF.Visible = false
		ctrlF.Visible = true
		paintModes()
	else
		passBox.Text = ""
		passBox.PlaceholderText = "Clave incorrecta"
	end
end)

local function getTargetPos(char)
	if not char then return nil end
	local root = char:FindFirstChild("HumanoidRootPart")
	local head = char:FindFirstChild("Head")
	local torso = char:FindFirstChild("UpperTorso") or char:FindFirstChild("Torso")
	if aimMode == "Head" then
		return head and head.Position or (root and (root.Position + Vector3.new(0, 1.5, 0)))
	end
	return torso and (torso.Position + Vector3.new(0, Cfg.BodyOffsetY * 0.6, 0))
		or (root and (root.Position + Vector3.new(0, Cfg.BodyOffsetY, 0)))
end

local function closestAimPos()
	local cam = Workspace.CurrentCamera
	local myRoot = lp.Character and (lp.Character:FindFirstChild("HumanoidRootPart") or lp.Character:FindFirstChild("Head"))
	if not cam then return nil end

	local bestPos, bestScore = nil, math.huge
	local center = Vector2.new(cam.ViewportSize.X / 2, cam.ViewportSize.Y / 2)

	for _, plr in ipairs(Players:GetPlayers()) do
		if plr ~= lp and plr.Character then
			local hum = plr.Character:FindFirstChildOfClass("Humanoid")
			local root = plr.Character:FindFirstChild("HumanoidRootPart") or plr.Character:FindFirstChild("Head")
			if hum and hum.Health > 0 and root then
				local worldDist = myRoot and (root.Position - myRoot.Position).Magnitude or 0
				if worldDist <= Cfg.MaxDist then
					local p = getTargetPos(plr.Character)
					if p then
						local sp, onScr = cam:WorldToViewportPoint(p)
						if onScr and sp.Z > 0 then
							local screenDist = (Vector2.new(sp.X, sp.Y) - center).Magnitude
							if screenDist < bestScore then
								bestScore, bestPos = screenDist, p
							end
						end
					end
				end
			end
		end
	end
	return bestPos
end

RunService.RenderStepped:Connect(function()
	local cam = Workspace.CurrentCamera
	if not unlocked or not aimOn or locked or paused or not cam then
		box.Visible, line.Visible = false, false
		return
	end
	local p = closestAimPos()
	if not p then
		box.Visible, line.Visible = false, false
		return
	end
	local sp, onScr = cam:WorldToViewportPoint(p)
	if not onScr or sp.Z <= 0 then
		box.Visible, line.Visible = false, false
		return
	end

	local scale = 1000 / math.max(sp.Z, 1)
	local bw = math.clamp(scale * 0.7, 24, 140)
	local bh = math.clamp(scale * 1.1, 36, 200)
	box.Size = UDim2.new(0, bw, 0, bh)
	box.Position = UDim2.new(0, sp.X - bw / 2, 0, sp.Y - bh / 2)
	box.Visible = true

	local sPt = Vector2.new(cam.ViewportSize.X / 2, cam.ViewportSize.Y)
	local ePt = Vector2.new(sp.X, sp.Y)
	local diff = ePt - sPt
	line.Size = UDim2.new(0, diff.Magnitude, 0, 2)
	line.Position = UDim2.new(0, (sPt.X + ePt.X) / 2, 0, (sPt.Y + ePt.Y) / 2)
	line.Rotation = math.deg(math.atan2(diff.Y, diff.X))
	line.Visible = true

	cam.CFrame = cam.CFrame:Lerp(CFrame.lookAt(cam.CFrame.Position, p), Cfg.Smooth)
end)
