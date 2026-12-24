-- Mini-tarea Lua: Evalúa el estilo de decisión en "Dilemas en 10 Segundos"
local M = {}

function M.evaluar_estilo(empatia, justicia, bienestar)
    local max_v = math.max(empatia, justicia, bienestar)
    local min_v = math.min(empatia, justicia, bienestar)
    if (max_v - min_v) <= 10 then
        return "Equilibrado", "Buscas armonía entre todas las personas."
    end
    if empatia >= justicia and empatia >= bienestar then
        if justicia >= bienestar then
            return "Mediador", "Priorizas el diálogo y la justicia en comunidad."
        end
        return "Protector", "Cuidas el bienestar emocional de quienes te rodean."
    end
    if justicia >= empatia and justicia >= bienestar then
        return "Justiciero", "Defiendes las reglas y el trato equitativo."
    end
    return "Pragmático", "Tomas decisiones directas orientadas al bienestar práctico."
end

return M
