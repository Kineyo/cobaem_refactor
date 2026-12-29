#pragma once

#include "domain/grade_calculator.hpp"

#include <cstdint>
#include <string>
#include <vector>

namespace cobaem::parsers {

struct DashboardProfile {
    std::string nombre_completo;
    std::string matricula;
    std::string estado;
    std::string inscrito;
    std::string capacitacion;
    std::string semestre;
    std::string grupo_actual;
    std::string plantel;
    bool valid = false;
};

struct MateriaRecord {
    int numero = 0;
    std::string nombre;
    int semestre = 0;
    std::string clave;
    std::string materia_id;
    std::string tipo;
};

struct PagoRecord {
    int row_index = 0;
    std::string fecha_vigencia;
    std::string periodo;
    std::string referencia;
    std::string total;
    std::string concepto;
    std::string materia;
    std::string detalle;
    std::string detalle_link;
};

struct DocenteRecord {
    int numero = 0;
    std::string docente;
    std::string materia;
    std::string semestre;
};

struct SeccionEstadoRecord {
    std::string seccion;
    std::string titulo;
    std::string mensaje;
    std::string manual_url;
    std::string action_endpoint;
    std::string items_json = "[]";
};

std::string fnv1a64_hex(const std::string& input);
std::string json_escape(const std::string& s);
std::string strip_html_tags(const std::string& html);
std::string decode_html_entities(const std::string& text);
std::string trim(const std::string& s);
std::string to_lower_ascii(const std::string& s);

DashboardProfile parse_dashboard_html(const std::string& html);
std::vector<cobaem::domain::GradeRecord> parse_calificaciones_html(const std::string& html);
std::vector<MateriaRecord> parse_materias_html(const std::string& html);
std::vector<PagoRecord> parse_pagos_html(const std::string& html);
std::vector<DocenteRecord> parse_docentes_html(const std::string& html);
SeccionEstadoRecord parse_evaluacion_html(const std::string& html);
SeccionEstadoRecord parse_solicitud_html(const std::string& html, const std::string& tipo);

} // namespace cobaem::parsers
