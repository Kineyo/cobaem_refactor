#include "domain/grade_calculator.hpp"

#include <algorithm>
#include <cmath>
#include <map>
#include <sstream>

namespace cobaem::domain {

namespace {

bool has_non_empty_grade(const std::string& s) {
    if (s.empty() || s == "-" || s == "—") return false;
    for (char c : s) {
        if (c != ' ' && c != '\t' && c != '\r' && c != '\n') return true;
    }
    return false;
}

std::optional<double> parse_double_opt(const std::string& s) {
    if (!has_non_empty_grade(s)) return std::nullopt;
    try {
        size_t idx = 0;
        double val = std::stod(s, &idx);
        if (std::isnan(val) || std::isinf(val)) return std::nullopt;
        return val;
    } catch (...) {
        return std::nullopt;
    }
}

std::optional<double> latest_recovery_grade(const GradeRecord& r) {
    if (auto v = parse_double_opt(r.r3); v.has_value()) return v;
    if (auto v = parse_double_opt(r.r2); v.has_value()) return v;
    if (auto v = parse_double_opt(r.r1); v.has_value()) return v;
    return std::nullopt;
}

int round_school_grade(double value) {
    if (value < 6.0) {
        return 5;
    }
    if (value > 10.0) {
        return 10;
    }
    return static_cast<int>(std::floor(value + 0.5 + 1e-9));
}

} // namespace

ComputedGrade evaluate_grade(const GradeRecord& record) {
    ComputedGrade out;
    out.raw = record;

    // Recuperaciones
    out.en_recuperacion = has_non_empty_grade(record.r1)
        || has_non_empty_grade(record.r2)
        || has_non_empty_grade(record.r3);

    if (record.p1.has_value() && record.p2.has_value()) {
        double avg = (*record.p1 + *record.p2) / 2.0;
        // Redondear visualmente solo al final; conservar precisión interna.
        out.promedio_parcial = avg;

        bool tf_present = record.trabajo_final.has_value() && (*record.trabajo_final > 0.0);
        if (avg >= 8.0) {
            out.exento = true;
            out.requiere_tf = tf_present; // solo si el servidor explícitamente reportó TF
            if (tf_present) {
                out.aplica_tf_sumado = true;
                double total = std::min(10.0, avg + *record.trabajo_final);
                out.final_calculado = total;
                out.final_redondeado = round_school_grade(total);
            } else {
                out.aplica_tf_sumado = false;
                out.final_calculado = std::min(10.0, avg);
                out.final_redondeado = round_school_grade(avg);
            }
        } else if (avg >= 6.0 && avg < 8.0) {
            // Rango 6.0 - 7.99: no exenta; se habilita Trabajo Final aparte.
            out.exento = false;
            out.requiere_tf = true;
            if (tf_present) {
                out.aplica_tf_sumado = true;
                double total = std::min(10.0, avg + *record.trabajo_final);
                out.final_calculado = total;
                out.final_redondeado = round_school_grade(total);
            } else {
                out.aplica_tf_sumado = false;
                out.final_calculado = avg;
                out.final_redondeado = round_school_grade(avg);
            }
        } else {
            // Menor a 6.0
            out.exento = false;
            out.requiere_tf = tf_present;
            double total = std::min(10.0, avg + (tf_present ? *record.trabajo_final : 0.0));
            out.aplica_tf_sumado = tf_present;
            out.final_calculado = total;
            out.final_redondeado = round_school_grade(total);
        }
    } else if (record.trabajo_final.has_value() && *record.trabajo_final > 0.0) {
        out.requiere_tf = true;
    }

    return out;
}

GradesSummary summarize_grades(const std::vector<ComputedGrade>& grades) {
    GradesSummary summary;
    std::map<int, SemesterSummary> by_sem;
    std::map<int, double> sem_sum;

    double global_sum = 0.0;

    for (const auto& g : grades) {
        summary.total_materias++;
        auto& ss = by_sem[g.raw.semestre];
        ss.semestre = g.raw.semestre;
        ss.total_materias++;

        if (g.requiere_tf) {
            summary.elegibles_tf++;
            ss.elegibles_tf++;
        }
        if (g.aplica_tf_sumado) {
            summary.con_tf++;
            ss.con_tf++;
        }
        if (g.en_recuperacion) {
            summary.con_recuperacion++;
            ss.con_recuperacion++;
        }

        // Usar la calificación final oficial si existe y es numérica; si no, la calculada redondeada.
        // Si reprobó ordinario (< 6.0) y existe recuperación válida (R1/R2/R3), usar la última recuperación.
        std::optional<double> official = parse_double_opt(g.raw.final_oficial);
        std::optional<double> effective;
        if (official.has_value()) {
            effective = official;
        } else if (g.final_redondeado.has_value()) {
            effective = static_cast<double>(*g.final_redondeado);
        } else if (g.final_calculado.has_value()) {
            effective = g.final_calculado;
        }

        if (effective.has_value() && *effective < 6.0) {
            if (auto rec = latest_recovery_grade(g.raw); rec.has_value()) {
                effective = rec;
            }
        } else if (!effective.has_value()) {
            if (auto rec = latest_recovery_grade(g.raw); rec.has_value()) {
                effective = rec;
            }
        }

        if (effective.has_value()) {
            summary.con_calificacion++;
            ss.con_calificacion++;
            double clamped = std::min(10.0, *effective);
            global_sum += clamped;
            sem_sum[g.raw.semestre] += clamped;
            if (clamped >= 6.0) {
                summary.aprobadas++;
                ss.aprobadas++;
            }
        }
    }

    if (summary.con_calificacion > 0) {
        summary.promedio_general = global_sum / static_cast<double>(summary.con_calificacion);
    }

    for (auto& [sem, ss] : by_sem) {
        if (ss.con_calificacion > 0) {
            ss.promedio = sem_sum[sem] / static_cast<double>(ss.con_calificacion);
        }
        summary.por_semestre.push_back(ss);
    }

    return summary;
}

} // namespace cobaem::domain
