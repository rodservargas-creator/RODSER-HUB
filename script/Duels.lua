-- RODSER HUB - Autoapuntado + Icono flotante movible y minimizable
local Players = game:GetService("Players")
local RunService = game:GetService("RunService")
local UserInputService = game:GetService("UserInputService")
local Workspace = game:GetService("Workspace")
local HttpService = game:GetService("HttpService")

local localPlayer = Players.LocalPlayer
if not localPlayer then
	Players:GetPropertyChangedSignal("LocalPlayer"):Wait()
	localPlayer = Players.LocalPlayer
end

local Config = {
	Password = "DeGoBooM",
	ControlUrl = "https://raw.githubusercontent.com/rodservargas-creator/RODSER-HUB/main/script/control.json",
	AimSmoothness = 0.22,
	MaxDistance = 600,
	BodyOffsetY = -0.35, -- Mitad del pecho y un poco más abajo
	-- ID de imagen en Roblox del cuchillo / pistolita vs cuchillo, ej. "rbxassetid://1234567890"
	KnifeIconAssetId = "",
	IconFallbackText = "🔪",
	StartMinimized = false
}

local remoteLocked = false
local remotePaused = false
local remoteStatusMessage = "Script bloqueado desde el panel."

local function syncRemoteControl()
	if not Config.ControlUrl or Config.ControlUrl == "" then return end
	local ok, raw = pcall(function()
		local sep = string.find(Config.ControlUrl, "?") and "&" or "?"
		return game:HttpGet(Config.ControlUrl .. sep .. "t=" .. tostring(os.time()))
	end)
	if ok and type(raw) == "string" and raw ~= "" then
		local decodedOk, data = pcall(function()
			return HttpService:JSONDecode(raw)
		end)
		if decodedOk and type(data) == "table" then
			if type(data.public_key) == "string" and data.public_key ~= "" then
				Config.Password = data.public_key
			end
			remoteLocked = (data.locked == true)
			remotePaused = (data.paused == true)
			if type(data.status_message) == "string" and data.status_message ~= "" then
				remoteStatusMessage = data.status_message
			end
		end
	end
end

task.spawn(syncRemoteControl)

local aimEnabled = false
local unlocked = false
local menuOpen = not Config.StartMinimized
local aimMode = "Head" -- "Head" o "Body"

local function getSafeGuiParent()
	if type(gethui) == "function" then
		local ok, hui = pcall(gethui)
		if ok and hui then return hui end
	end
	local okCore, coreGui = pcall(function()
		return game:GetService("CoreGui")
	end)
	if okCore and coreGui then
		local testProbe = Instance.new("Folder")
		local canParent = pcall(function()
			testProbe.Parent = coreGui
			testProbe:Destroy()
		end)
		if canParent then
			return coreGui
		end
	end
	return localPlayer:WaitForChild("PlayerGui")
end

local parentGui = getSafeGuiParent()
pcall(function()
	local old = parentGui:FindFirstChild("RodserAimGui")
	if old then old:Destroy() end
end)

local screenGui = Instance.new("ScreenGui")
screenGui.Name = "RodserAimGui"
screenGui.ResetOnSpawn = false
screenGui.IgnoreGuiInset = true
screenGui.ZIndexBehavior = Enum.ZIndexBehavior.Sibling
screenGui.Parent = parentGui

-- Overlay para visuales (cuadro que sigue y antenita)
local espFolder = Instance.new("Folder")
espFolder.Name = "RodserAimVisuals"
espFolder.Parent = screenGui

local boxFrame = Instance.new("Frame")
boxFrame.Name = "TargetBox"
boxFrame.BackgroundTransparency = 1
boxFrame.BorderSizePixel = 0
boxFrame.Visible = false
boxFrame.Parent = espFolder

local boxStroke = Instance.new("UIStroke")
boxStroke.Color = Color3.fromRGB(94, 161, 255)
boxStroke.Thickness = 2
boxStroke.Parent = boxFrame

local tracerLine = Instance.new("Frame")
tracerLine.Name = "Antenita"
tracerLine.BackgroundColor3 = Color3.fromRGB(94, 161, 255)
tracerLine.BorderSizePixel = 0
tracerLine.AnchorPoint = Vector2.new(0.5, 0.5)
tracerLine.Visible = false
tracerLine.Parent = espFolder

-- Icono flotante arrastrable para acomodar y minimizar/abrir el menú
local menuBubbleBtn = Instance.new("ImageButton")
menuBubbleBtn.Name = "MenuKnifeBubble"
menuBubbleBtn.Size = UDim2.new(0, 52, 0, 52)
menuBubbleBtn.Position = UDim2.new(0.08, 0, 0.45, 0)
menuBubbleBtn.BackgroundColor3 = Color3.fromRGB(22, 30, 44)
menuBubbleBtn.BorderSizePixel = 0
menuBubbleBtn.Active = true
menuBubbleBtn.Parent = screenGui

local bubbleCorner = Instance.new("UICorner")
bubbleCorner.CornerRadius = UDim.new(1, 0)
bubbleCorner.Parent = menuBubbleBtn

local bubbleStroke = Instance.new("UIStroke")
bubbleStroke.Color = Color3.fromRGB(94, 161, 255)
bubbleStroke.Thickness = 2
bubbleStroke.Parent = menuBubbleBtn

if Config.KnifeIconAssetId ~= "" then
	menuBubbleBtn.Image = Config.KnifeIconAssetId
	menuBubbleBtn.ScaleType = Enum.ScaleType.Fit
else
	local iconLabel = Instance.new("TextLabel")
	iconLabel.Size = UDim2.new(1, 0, 1, 0)
	iconLabel.BackgroundTransparency = 1
	iconLabel.Text = Config.IconFallbackText
	iconLabel.TextColor3 = Color3.fromRGB(255, 255, 255)
	iconLabel.TextSize = 22
	iconLabel.Font = Enum.Font.GothamBold
	iconLabel.Parent = menuBubbleBtn
end

-- Menú flotante con barrita tipo iPhone
local panel = Instance.new("Frame")
panel.Name = "MainPanel"
panel.Size = UDim2.new(0, 220, 0, 146)
panel.Position = UDim2.new(0.5, -110, 0.2, 0)
panel.BackgroundColor3 = Color3.fromRGB(16, 20, 28)
panel.BorderSizePixel = 0
panel.Active = true
panel.Visible = menuOpen
panel.Parent = screenGui

local panelCorner = Instance.new("UICorner")
panelCorner.CornerRadius = UDim.new(0, 14)
panelCorner.Parent = panel

local panelStroke = Instance.new("UIStroke")
panelStroke.Color = Color3.fromRGB(55, 70, 95)
panelStroke.Thickness = 1.5
panelStroke.Parent = panel

-- Barrita tipo iPhone arriba para arrastrar el panel
local grabArea = Instance.new("Frame")
grabArea.Name = "IphoneBarArea"
grabArea.Size = UDim2.new(1, 0, 0, 26)
grabArea.BackgroundTransparency = 1
grabArea.Parent = panel

local iphoneBar = Instance.new("Frame")
iphoneBar.Name = "IphoneBar"
iphoneBar.Size = UDim2.new(0, 44, 0, 5)
iphoneBar.Position = UDim2.new(0.5, -22, 0.5, -2)
iphoneBar.BackgroundColor3 = Color3.fromRGB(160, 175, 195)
iphoneBar.BorderSizePixel = 0
iphoneBar.Parent = grabArea

local barCorner = Instance.new("UICorner")
barCorner.CornerRadius = UDim.new(1, 0)
barCorner.Parent = iphoneBar

do
	local dragging = false
	local dragInput = nil
	local dragStart = Vector3.new(0, 0, 0)
	local startPos = UDim2.new()

	local function updateDrag(input)
		local delta = input.Position - dragStart
		panel.Position = UDim2.new(
			startPos.X.Scale,
			startPos.X.Offset + delta.X,
			startPos.Y.Scale,
			startPos.Y.Offset + delta.Y
		)
	end

	grabArea.InputBegan:Connect(function(input)
		if input.UserInputType == Enum.UserInputType.MouseButton1 or input.UserInputType == Enum.UserInputType.Touch then
			dragging = true
			dragStart = input.Position
			startPos = panel.Position
			dragInput = input
			input.Changed:Connect(function()
				if input.UserInputState == Enum.UserInputState.End then
					dragging = false
				end
			end)
		end
	end)

	grabArea.InputChanged:Connect(function(input)
		if input.UserInputType == Enum.UserInputType.MouseMovement or input.UserInputType == Enum.UserInputType.Touch then
			dragInput = input
		end
	end)

	UserInputService.InputChanged:Connect(function(input)
		if dragging and input == dragInput then
			updateDrag(input)
		end
	end)
end

-- Vista de contraseña
local lockContainer = Instance.new("Frame")
lockContainer.Name = "LockContainer"
lockContainer.Size = UDim2.new(1, -24, 1, -34)
lockContainer.Position = UDim2.new(0, 12, 0, 28)
lockContainer.BackgroundTransparency = 1
lockContainer.Parent = panel

local passBox = Instance.new("TextBox")
passBox.Size = UDim2.new(1, 0, 0, 34)
passBox.Position = UDim2.new(0, 0, 0, 4)
passBox.BackgroundColor3 = Color3.fromRGB(28, 36, 50)
passBox.TextColor3 = Color3.fromRGB(245, 248, 255)
passBox.PlaceholderText = "Contraseña..."
passBox.PlaceholderColor3 = Color3.fromRGB(130, 145, 165)
passBox.Text = ""
passBox.ClearTextOnFocus = false
passBox.TextSize = 14
passBox.Font = Enum.Font.GothamMedium
passBox.Parent = lockContainer

local passCorner = Instance.new("UICorner")
passCorner.CornerRadius = UDim.new(0, 8)
passCorner.Parent = passBox

local unlockBtn = Instance.new("TextButton")
unlockBtn.Size = UDim2.new(1, 0, 0, 32)
unlockBtn.Position = UDim2.new(0, 0, 0, 46)
unlockBtn.BackgroundColor3 = Color3.fromRGB(45, 110, 220)
unlockBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
unlockBtn.Text = "Entrar"
unlockBtn.TextSize = 13
unlockBtn.Font = Enum.Font.GothamBold
unlockBtn.Parent = lockContainer

local unlockCorner = Instance.new("UICorner")
unlockCorner.CornerRadius = UDim.new(0, 8)
unlockCorner.Parent = unlockBtn

-- Controles desbloqueados: botón de activar + selector Cabeza / Cuerpo
local controlsContainer = Instance.new("Frame")
controlsContainer.Name = "ControlsContainer"
controlsContainer.Size = UDim2.new(1, -24, 1, -34)
controlsContainer.Position = UDim2.new(0, 12, 0, 28)
controlsContainer.BackgroundTransparency = 1
controlsContainer.Visible = false
controlsContainer.Parent = panel

local toggleBtn = Instance.new("TextButton")
toggleBtn.Name = "AimToggleButton"
toggleBtn.Size = UDim2.new(1, 0, 0, 42)
toggleBtn.Position = UDim2.new(0, 0, 0, 0)
toggleBtn.BackgroundColor3 = Color3.fromRGB(36, 44, 58)
toggleBtn.TextColor3 = Color3.fromRGB(240, 245, 255)
toggleBtn.Text = "AUTOAPUNTADO: OFF"
toggleBtn.TextSize = 13
toggleBtn.Font = Enum.Font.GothamBold
toggleBtn.Parent = controlsContainer

local toggleCorner = Instance.new("UICorner")
toggleCorner.CornerRadius = UDim.new(0, 10)
toggleCorner.Parent = toggleBtn

local headBtn = Instance.new("TextButton")
headBtn.Name = "HeadModeButton"
headBtn.Size = UDim2.new(0.48, 0, 0, 34)
headBtn.Position = UDim2.new(0, 0, 0, 50)
headBtn.BackgroundColor3 = Color3.fromRGB(45, 110, 220)
headBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
headBtn.Text = "Cabeza"
headBtn.TextSize = 13
headBtn.Font = Enum.Font.GothamBold
headBtn.Parent = controlsContainer

local headCorner = Instance.new("UICorner")
headCorner.CornerRadius = UDim.new(0, 8)
headCorner.Parent = headBtn

local bodyBtn = Instance.new("TextButton")
bodyBtn.Name = "BodyModeButton"
bodyBtn.Size = UDim2.new(0.48, 0, 0, 34)
bodyBtn.Position = UDim2.new(0.52, 0, 0, 50)
bodyBtn.BackgroundColor3 = Color3.fromRGB(28, 36, 50)
bodyBtn.TextColor3 = Color3.fromRGB(210, 220, 235)
bodyBtn.Text = "Cuerpo"
bodyBtn.TextSize = 13
bodyBtn.Font = Enum.Font.GothamBold
bodyBtn.Parent = controlsContainer

local bodyCorner = Instance.new("UICorner")
bodyCorner.CornerRadius = UDim.new(0, 8)
bodyCorner.Parent = bodyBtn

local function refreshModeButtons()
	if aimMode == "Head" then
		headBtn.BackgroundColor3 = Color3.fromRGB(45, 110, 220)
		headBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
		bodyBtn.BackgroundColor3 = Color3.fromRGB(28, 36, 50)
		bodyBtn.TextColor3 = Color3.fromRGB(210, 220, 235)
	else
		bodyBtn.BackgroundColor3 = Color3.fromRGB(45, 110, 220)
		bodyBtn.TextColor3 = Color3.fromRGB(255, 255, 255)
		headBtn.BackgroundColor3 = Color3.fromRGB(28, 36, 50)
		headBtn.TextColor3 = Color3.fromRGB(210, 220, 235)
	end
end

local function setAimState(state)
	if not unlocked then return end
	if remoteLocked or remotePaused then
		aimEnabled = false
		toggleBtn.Text = remoteLocked and "BLOQUEADO" or "PAUSADO"
		toggleBtn.BackgroundColor3 = Color3.fromRGB(160, 45, 45)
		boxFrame.Visible = false
		tracerLine.Visible = false
		return
	end
	aimEnabled = state
	if aimEnabled then
		toggleBtn.Text = "AUTOAPUNTADO: ON"
		toggleBtn.BackgroundColor3 = Color3.fromRGB(34, 150, 90)
		bubbleStroke.Color = Color3.fromRGB(52, 211, 153)
	else
		toggleBtn.Text = "AUTOAPUNTADO: OFF"
		toggleBtn.BackgroundColor3 = Color3.fromRGB(36, 44, 58)
		bubbleStroke.Color = Color3.fromRGB(94, 161, 255)
		boxFrame.Visible = false
		tracerLine.Visible = false
	end
end

-- Arrastrar icono flotante y minimizar/abrir el menú al tocar sin arrastrar
do
	local dragging = false
	local movedEnough = false
	local dragInput = nil
	local dragStart = Vector3.new(0, 0, 0)
	local startPos = UDim2.new()

	local function updateDrag(input)
		local delta = input.Position - dragStart
		if delta.Magnitude > 6 then
			movedEnough = true
		end
		menuBubbleBtn.Position = UDim2.new(
			startPos.X.Scale,
			startPos.X.Offset + delta.X,
			startPos.Y.Scale,
			startPos.Y.Offset + delta.Y
		)
	end

	menuBubbleBtn.InputBegan:Connect(function(input)
		if input.UserInputType == Enum.UserInputType.MouseButton1 or input.UserInputType == Enum.UserInputType.Touch then
			dragging = true
			movedEnough = false
			dragStart = input.Position
			startPos = menuBubbleBtn.Position
			dragInput = input

			input.Changed:Connect(function()
				if input.UserInputState == Enum.UserInputState.End then
					dragging = false
					if not movedEnough then
						menuOpen = not menuOpen
						panel.Visible = menuOpen
					end
				end
			end)
		end
	end)

	menuBubbleBtn.InputChanged:Connect(function(input)
		if input.UserInputType == Enum.UserInputType.MouseMovement or input.UserInputType == Enum.UserInputType.Touch then
			dragInput = input
		end
	end)

	UserInputService.InputChanged:Connect(function(input)
		if dragging and input == dragInput then
			updateDrag(input)
		end
	end)
end

headBtn.MouseButton1Click:Connect(function()
	aimMode = "Head"
	refreshModeButtons()
end)

bodyBtn.MouseButton1Click:Connect(function()
	aimMode = "Body"
	refreshModeButtons()
end)

unlockBtn.MouseButton1Click:Connect(function()
	unlockBtn.Text = "Verificando..."
	syncRemoteControl()
	unlockBtn.Text = "Entrar"

	if remoteLocked then
		passBox.Text = ""
		passBox.PlaceholderText = "Script apagado"
		return
	end

	if passBox.Text == Config.Password then
		unlocked = true
		lockContainer.Visible = false
		controlsContainer.Visible = true
		refreshModeButtons()
	else
		passBox.Text = ""
		passBox.PlaceholderText = "Clave incorrecta"
	end
end)

toggleBtn.MouseButton1Click:Connect(function()
	setAimState(not aimEnabled)
end)

task.spawn(function()
	while screenGui and screenGui.Parent do
		task.wait(12)
		syncRemoteControl()
		if unlocked and (remoteLocked or remotePaused) then
			setAimState(false)
		end
	end
end)

local function getAimPosition(character)
	if not character then return nil, nil end
	local root = character:FindFirstChild("HumanoidRootPart")
	local head = character:FindFirstChild("Head")
	local upperTorso = character:FindFirstChild("UpperTorso")

	if aimMode == "Head" then
		local pos = head and head.Position or (root and (root.Position + Vector3.new(0, 1.5, 0)))
		return pos, root or head
	else
		local basePos = upperTorso and (upperTorso.Position + Vector3.new(0, Config.BodyOffsetY * 0.6, 0))
			or (root and (root.Position + Vector3.new(0, Config.BodyOffsetY, 0)))
		return basePos, root or upperTorso or head
	end
end

local function getClosestTarget()
	local camera = Workspace.CurrentCamera
	if not camera then return nil, nil end
	local myChar = localPlayer.Character
	local myRoot = myChar and myChar:FindFirstChild("HumanoidRootPart")
	if not myRoot then return nil, nil end

	local bestPos = nil
	local bestAnchor = nil
	local bestScreenDist = Config.MaxDistance
	local centerScreen = Vector2.new(camera.ViewportSize.X / 2, camera.ViewportSize.Y / 2)

	for _, plr in ipairs(Players:GetPlayers()) do
		if plr ~= localPlayer and plr.Character then
			local hum = plr.Character:FindFirstChildOfClass("Humanoid")
			local root = plr.Character:FindFirstChild("HumanoidRootPart")
			if hum and hum.Health > 0 and root then
				local worldDist = (root.Position - myRoot.Position).Magnitude
				if worldDist <= Config.MaxDistance then
					local aimPos, anchorPart = getAimPosition(plr.Character)
					if aimPos and anchorPart then
						local screenPos, onScreen = camera:WorldToViewportPoint(aimPos)
						if onScreen and screenPos.Z > 0 then
							local screenDist = (Vector2.new(screenPos.X, screenPos.Y) - centerScreen).Magnitude
							if screenDist < bestScreenDist then
								bestScreenDist = screenDist
								bestPos = aimPos
								bestAnchor = anchorPart
							end
						end
					end
				end
			end
		end
	end

	return bestPos, bestAnchor
end

local function updateVisuals(aimPos, anchorPart)
	local camera = Workspace.CurrentCamera
	if not camera or not aimPos or not anchorPart then
		boxFrame.Visible = false
		tracerLine.Visible = false
		return
	end

	local pos, onScreen = camera:WorldToViewportPoint(aimPos)
	if not onScreen or pos.Z <= 0 then
		boxFrame.Visible = false
		tracerLine.Visible = false
		return
	end

	local scale = 1000 / math.max(pos.Z, 1)
	local boxW = math.clamp(scale * 0.7, 24, 140)
	local boxH = math.clamp(scale * 1.1, 36, 200)

	boxFrame.Size = UDim2.new(0, boxW, 0, boxH)
	boxFrame.Position = UDim2.new(0, pos.X - (boxW / 2), 0, pos.Y - (boxH / 2))
	boxFrame.Visible = true

	local startPt = Vector2.new(camera.ViewportSize.X / 2, camera.ViewportSize.Y)
	local endPt = Vector2.new(pos.X, pos.Y)
	local diff = endPt - startPt
	local length = diff.Magnitude
	local angle = math.deg(math.atan2(diff.Y, diff.X))

	tracerLine.Size = UDim2.new(0, length, 0, 2)
	tracerLine.Position = UDim2.new(0, (startPt.X + endPt.X) / 2, 0, (startPt.Y + endPt.Y) / 2)
	tracerLine.Rotation = angle
	tracerLine.Visible = true
end

RunService.RenderStepped:Connect(function()
	if not unlocked or not aimEnabled or remoteLocked or remotePaused then
		boxFrame.Visible = false
		tracerLine.Visible = false
		return
	end

	local camera = Workspace.CurrentCamera
	if not camera then return end

	local aimPos, anchorPart = getClosestTarget()
	updateVisuals(aimPos, anchorPart)

	if aimPos then
		local camPos = camera.CFrame.Position
		local desiredCFrame = CFrame.lookAt(camPos, aimPos)
		camera.CFrame = camera.CFrame:Lerp(desiredCFrame, Config.AimSmoothness)
	end
end)
```[span_0](start_span)[span_0](end_span)[span_1](start_span)[span_1](end_span)

http://googleusercontent.com/lmdx_content/dViTvmaBJzTEtqRtmkPFAhlRiJnBYjFlUXYAQhDogFYyrUJLTKWDgcAmOcejbgkwwmaZnLlDhHHHqUOqZFbTQUinMLziTOXcNkRxdyoSYJTQNYdsyHYTfbqxMMsGvjPXSjfaXwnGzkIfIRppzlRVxAQntfgVhYwLsMECZUuSmsgPMlxUyPIsIKgLEPqRbQzwpSyePcCiCbScQmUuYKpJvmKOMiXQxHRkupcrpEJIftNHfmHQenWOugNBfaqzgaFxLJCpWrYrBwmGfPLozAjbAOyQwUkFQFhIPTicZIxzVrcCCBPzCkaBtZUDUtDzYngvljAaEubIIKWDyfmykfnTmOhPAmUamMJaXbtrMqRLwfjnGueaIhmsBmjWWlRYRNMxYfPCzTwLhcixgIEfKzhksuUKcJlrUJAXMLUXRyuBxNiLfYlAWaDUSREqGRlahTRQmpXRXrhyNGtWrxHQOICIKTdNqKBbodXtIbeKBGPJTKpNReQPTgbdXyLlwcwvkIvP146668

