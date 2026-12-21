-- RODSER HUB • LocalScript (StarterPlayerScripts)
local HttpService = game:GetService("HttpService")
local Players = game:GetService("Players")
local RunService = game:GetService("RunService")
local StarterGui = game:GetService("StarterGui")
local UserInputService = game:GetService("UserInputService")
local Workspace = game:GetService("Workspace")

local player = Players.LocalPlayer
local camera = Workspace.CurrentCamera

local Config = {
	ControlUrl = "https://raw.githubusercontent.com/rodservargas-creator/RODSER-HUB/main/script/global/control.json",
	PublicKeyFallback = "Japon505",
	AdminKeyFallback = "ADMIN-RODSER",
	AssistEnabled = true,
	MaxDistance = 180,
	DragReleaseThreshold = 14,
	ReleaseCooldown = 0.35,
	Responsiveness = 22,
	LeadTime = 0.08,
	RequireLineOfSight = true
}

local hubLoaded = false
local lockedTarget: BasePart? = nil
local manualOverrideUntil = 0
local renderConn: RBXScriptConnection? = nil

local function notify(title, text)
	pcall(function()
		StarterGui:SetCore("SendNotification", {
			Title = tostring(title),
			Text = tostring(text),
			Duration = 5
		})
	end)
end

local function fetchControl()
	local ok, raw = pcall(function()
		return game:HttpGet(Config.ControlUrl)
	end)
	if not ok or type(raw) ~= "string" or raw == "" then
		return nil, tostring(raw or "HttpGet sin respuesta")
	end

	local decodedOk, data = pcall(function()
		return HttpService:JSONDecode(raw)
	end)
	if decodedOk and type(data) == "table" then
		return data, nil
	end
	return nil, "JSON inválido en control.json"
end

local function validarClave(inputKey, controlData)
	local cleanInput = tostring(inputKey or ""):gsub("^%s+", ""):gsub("%s+$", "")
	if cleanInput == "" then
		return false, "none", "Ingresa una clave."
	end

	local adminKey = (controlData and controlData.admin_key) or Config.AdminKeyFallback
	local publicKey = (controlData and controlData.public_key) or Config.PublicKeyFallback

	if cleanInput == tostring(adminKey) then
		return true, "admin", "Acceso de administrador concedido."
	end
	if cleanInput == tostring(publicKey) then
		return true, "client", "Acceso de cliente concedido."
	end
	return false, "invalid", "Clave incorrecta."
end

local function isEnemyCharacter(model: Model): BasePart?
	local myChar = player.Character
	if not myChar or model == myChar then return nil end

	local humanoid = model:FindFirstChildOfClass("Humanoid")
	local root = model:FindFirstChild("Head") or model:FindFirstChild("HumanoidRootPart")
	if not humanoid or humanoid.Health <= 0 or not root or not root:IsA("BasePart") then
		return nil
	end

	local targetPlayer = Players:GetPlayerFromCharacter(model)
	if targetPlayer and player.Team and targetPlayer.Team == player.Team then
		return nil
	end
	if model:GetAttribute("Team") ~= nil and player:GetAttribute("Team") ~= nil then
		if model:GetAttribute("Team") == player:GetAttribute("Team") then
			return nil
		end
	end

	return root
end

local function hasLineOfSight(origin: Vector3, targetPart: BasePart): boolean
	if not Config.RequireLineOfSight then return true end
	local params = RaycastParams.new()
	params.FilterType = Enum.RaycastFilterType.Exclude
	params.FilterDescendantsInstances = { player.Character, targetPart.Parent }
	local result = Workspace:Raycast(origin, targetPart.Position - origin, params)
	return result == nil
end

local function findBestEnemy(): BasePart?
	camera = Workspace.CurrentCamera
	if not camera then return nil end

	local camPos = camera.CFrame.Position
	local camLook = camera.CFrame.LookVector
	local bestPart: BasePart? = nil
	local bestScore = math.huge

	-- Busca primero en personajes de jugadores y luego en modelos con Humanoid
	for _, plr in ipairs(Players:GetPlayers()) do
		if plr ~= player and plr.Character then
			local part = isEnemyCharacter(plr.Character)
			if part then
				local toTarget = part.Position - camPos
				local dist = toTarget.Magnitude
				if dist <= Config.MaxDistance then
					local anglePenalty = 1 - math.clamp(camLook:Dot(toTarget.Unit), -1, 1)
					if anglePenalty < 0.22 and hasLineOfSight(camPos, part) then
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

local function iniciarAsistenciaEnemigos()
	if renderConn then
		renderConn:Disconnect()
		renderConn = nil
	end

	UserInputService.InputChanged:Connect(function(input, gameProcessed)
		if gameProcessed then return end
		if input.UserInputType == Enum.UserInputType.Touch or input.UserInputType == Enum.UserInputType.MouseMovement then
			if input.Delta.Magnitude >= Config.DragReleaseThreshold then
				lockedTarget = nil
				manualOverrideUntil = os.clock() + Config.ReleaseCooldown
			end
		end
	end)

	renderConn = RunService.RenderStepped:Connect(function(dt: number)
		if not hubLoaded or not Config.AssistEnabled then return end
		camera = Workspace.CurrentCamera
		if not camera then return end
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
			local predictedPos = lockedTarget.Position + (lockedTarget.AssemblyLinearVelocity * Config.LeadTime)
			local desiredCFrame = CFrame.lookAt(camera.CFrame.Position, predictedPos)
			local alpha = 1 - math.exp(-Config.Responsiveness * dt)
			camera.CFrame = camera.CFrame:Lerp(desiredCFrame, alpha)
		end
	end)
end

local function cargarScriptRemoto(controlData)
	local rawUrl = controlData and controlData.script_raw_url
	if type(rawUrl) ~= "string" or rawUrl == "" then
		return false, "Falta script_raw_url en control.json"
	end

	local okGet, code = pcall(function()
		return game:HttpGet(rawUrl)
	end)
	if not okGet or type(code) ~= "string" or code == "" then
		return false, "No se pudo descargar el script desde GitHub"
	end

	local fn, loadErr = loadstring(code)
	if not fn then
		return false, "Error de sintaxis en el script: " .. tostring(loadErr)
	end

	local okRun, runErr = pcall(fn)
	if not okRun then
		return false, "Error al ejecutar el script: " .. tostring(runErr)
	end

	return true, nil
end

local function iniciarHub(claveIngresada)
	if not player.Character then
		player.CharacterAdded:Wait()
	end

	local controlData, fetchErr = fetchControl()
	if controlData and controlData.locked == true then
		notify("RODSER HUB", tostring(controlData.status_message or "Sistema bloqueado temporalmente."))
		return
	end

	local valida, rol, motivo = validarClave(claveIngresada, controlData)
	if not valida then
		notify("RODSER HUB", motivo)
		return
	end

	hubLoaded = true
	iniciarAsistenciaEnemigos()
	notify("RODSER HUB", motivo .. " (" .. string.upper(rol) .. ")")

	if controlData and controlData.script_raw_url then
		local okScript, errScript = cargarScriptRemoto(controlData)
		if not okScript then
			notify("RODSER HUB • Aviso", errScript)
		end
	end

	print("[RODSER HUB] Listo para:", player.Name, "| Rol:", rol, fetchErr and ("| Offline: " .. fetchErr) or "")
end

task.spawn(function()
	iniciarHub(Config.PublicKeyFallback)
end)
