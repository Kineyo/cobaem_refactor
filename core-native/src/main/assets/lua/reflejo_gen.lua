-- Mini-tarea Lua: Genera retos rápidos para "Reflejo Matemático / Lógico"
local M = {}

local colores = { "ROJO", "AZUL", "VERDE", "AMARILLO" }

function M.generar_reto(seed, nivel)
    math.randomseed(seed)
    local tipo = math.random(1, 3) -- 1=math, 2=mayor, 3=stroop
    if tipo == 1 then
        local lim = math.min(50, 10 + nivel * 3)
        local a = math.random(1, lim)
        local b = math.random(1, lim)
        local op = math.random(0, 1) == 0 and "+" or "-"
        if op == "-" and b > a then a, b = b, a end
        local res = (op == "+") and (a + b) or (a - b)
        return { tipo = "math", pregunta = a .. " " .. op .. " " .. b, correcta = tostring(res) }
    elseif tipo == 2 then
        local a = math.random(1, 99)
        local b = math.random(1, 99)
        if a == b then b = b + 1 end
        return { tipo = "mayor", pregunta = "¿Cuál es mayor?", a = a, b = b, correcta = tostring(math.max(a, b)) }
    else
        local palabra = colores[math.random(1, #colores)]
        local color_tinta = colores[math.random(1, #colores)]
        return { tipo = "stroop", palabra = palabra, tinta = color_tinta, correcta = color_tinta }
    end
end

return M
