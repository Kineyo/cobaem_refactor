#pragma once

#include <optional>
#include <string>
#include <vector>

namespace cobaem::domain {

struct GradeRecord {
    int semestre = 0;
    std::string materia_id;
    std::string materia;
    std::optional<double> p1;
    std::optional<double> p2;
    // Trabajo Final viene vacío por defecto; solo se llena cuando el alumno
    // no exentó con >= 8.0 o el servidor reporta un valor explícito.
    std::optional<double> trabajo_final;
    std::string final_oficial;
    std::string r1;
    std::string r2;
    std::string r3;
    std::string periodo;
};

struct ComputedGrade {
    GradeRecord raw;
    std::optional<double> promedio_parcial;
    bool exento = false;
    bool requiere_tf = false;        // true cuando 6.0 <= avg <= 7.99 (o tf explícito)
    bool aplica_tf_sumado = false;   // true cuando tf > 0 y se suma aparte
    std::optional<double> final_calculado;
    std::optional<int> final_redondeado;
    bool en_recuperacion = false;
};

struct SemesterSummary {
    int semestre = 0;
    int total_materias = 0;
    int con_calificacion = 0;
    int aprobadas = 0;
    int elegibles_tf = 0;
    int con_tf = 0;
    int con_recuperacion = 0;
    double promedio = 0.0;
};

struct GradesSummary {
    int total_materias = 0;
    int con_calificacion = 0;
    int aprobadas = 0;
    int elegibles_tf = 0;
    int con_tf = 0;
    int con_recuperacion = 0;
    double promedio_general = 0.0;
    std::vector<SemesterSummary> por_semestre;
};

ComputedGrade evaluate_grade(const GradeRecord& record);
GradesSummary summarize_grades(const std::vector<ComputedGrade>& grades);

} // namespace cobaem::domain
