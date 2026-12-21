-- LocalScript en StarterPlayerScripts (ejemplo para Roblox Studio)
local Players = game:GetService("Players")
local RunService = game:GetService("RunService")
local UserInputService = game:GetService("UserInputService")
local Workspace = game:GetService("Workspace")

local player = Players.LocalPlayer
local camera = Workspace.CurrentCamera

local AssistConfig = {
	Enabled = true,
	MaxDistance = 180,
	DragReleaseThreshold = 14, -- Pixeles de arrastre para soltar/pausar el fijado
	ReleaseCooldown = 0.35,    -- Segundos antes de reenganchar tras mover la pantalla
	Responsiveness = 22,       -- Mayor valor = menos retraso en movimiento
	LeadTime = 0.08,           -- Compensación suave de velocidad (seg)
	RequireLineOfSight = true
}

local lockedTarget: BasePart? = nil
local manualOverrideUntil = 0

-- 1. Liberar o pausar al mover la pantalla (táctil o ratón)
UserInputService.InputChanged:Connect(function(input, gameProcessed)
	if gameProcessed then return end
	if input.UserInputType == Enum.UserInputType.Touch or input.UserInputType == Enum.UserInputType.MouseMovement then
		local deltaMag = input.Delta.Magnitude
		if deltaMag >= AssistConfig.DragReleaseThreshold then
			lockedTarget = nil
			manualOverrideUntil = os.clock() + AssistConfig.ReleaseCooldown
		end
	end
end)

local function isEnemyCharacter(model: Model): BasePart?
	local myChar = player.Character
	if not myChar or model == myChar then return nil end

	local humanoid = model:FindFirstChildOfClass("Humanoid")
	local root = model:FindFirstChild("Head") or model:FindFirstChild("HumanoidRootPart")
	if not humanoid or humanoid.Health <= 0 or not root or not root:IsA("BasePart") then
		return nil
	end

	-- Filtra solo enemigos (ajusta según tu equipo o atributo en Studio)
	local targetPlayer = Players:GetPlayerFromCharacter(model)
	if targetPlayer and player.Team and targetPlayer.Team == player.Team then
		return nil
	end
	if model:GetAttribute("Team") == player:GetAttribute("Team") then
		return nil
	end

	return root
end

local function hasLineOfSight(origin: Vector3, targetPart: BasePart): boolean
	if not AssistConfig.RequireLineOfSight then return true end
	local params = RaycastParams.new()
	params.FilterType = Enum.RaycastFilterType.Exclude
	params.FilterDescendantsInstances = { player.Character, targetPart.Parent }

	local result = Workspace:Raycast(origin, targetPart.Position - origin, params)
	return result == nil
end

local function findBestEnemy(): BasePart?
	local camPos = camera.CFrame.Position
	local camLook = camera.CFrame.LookVector
	local bestPart: BasePart? = nil
	local bestScore = math.huge

	for _, obj in ipairs(Workspace:GetDescendants()) do
		if obj:IsA("Model") then
			local part = isEnemyCharacter(obj)
			if part then
				local toTarget = part.Position - camPos
				local dist = toTarget.Magnitude
				if dist <= AssistConfig.MaxDistance then
					local dir = toTarget.Unit
					local anglePenalty = 1 - math.clamp(camLook:Dot(dir), -1, 1)
					if anglePenalty < 0.18 and hasLineOfSight(camPos, part) then
						local score = dist * (1 + anglePenalty * 6)
						if score < bestScore then
							bestScore = score
							bestPart = part
						end
					end
				end
			end
		end
	end

	return bestPart
end

RunService.RenderStepped:Connect(function(dt: number)
	if not AssistConfig.Enabled or not camera then return end
	if os.clock() < manualOverrideUntil then return end

	if not lockedTarget or not lockedTarget.Parent then
		lockedTarget = findBestEnemy()
	else
		local hum = lockedTarget.Parent:FindFirstChildOfClass("Humanoid")
		if not hum or hum.Health <= 0 then
			lockedTarget = findBestEnemy()
		end
	end

	if lockedTarget then
		local predictedPos = lockedTarget.Position + (lockedTarget.AssemblyLinearVelocity * AssistConfig.LeadTime)
		local desiredCFrame = CFrame.lookAt(camera.CFrame.Position, predictedPos)
		local alpha = 1 - math.exp(-AssistConfig.Responsiveness * dt)
		camera.CFrame = camera.CFrame:Lerp(desiredCFrame, alpha)
	end
end)

