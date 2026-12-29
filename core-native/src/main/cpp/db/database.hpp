#pragma once

#include "domain/grade_calculator.hpp"
#include "parsers/siades_parser.hpp"

#include <cstdint>
#include <mutex>
#include <string>

struct sqlite3;

namespace cobaem::db {

class OfflineDatabase {
public:
    OfflineDatabase() = default;
    ~OfflineDatabase();

    OfflineDatabase(const OfflineDatabase&) = delete;
    OfflineDatabase& operator=(const OfflineDatabase&) = delete;

    bool init(const std::string& db_path);
    void close();
    bool is_open() const;

    // Control de sincronización con hash FNV-1a por matrícula (evita escrituras si el HTML no cambió).
    bool should_sync(const std::string& matricula, const std::string& seccion, int64_t max_age_seconds);
    int64_t last_sync_epoch(const std::string& matricula, const std::string& seccion);

    // Ingesta directa desde HTML crudo de SIADES (parseo + hash + transacción SQLite).
    bool ingest_dashboard_html(const std::string& matricula_hint, const std::string& html);
    bool ingest_calificaciones_html(const std::string& matricula, const std::string& html);
    bool ingest_materias_html(const std::string& matricula, const std::string& html);
    bool ingest_pagos_html(const std::string& matricula, const std::string& html);
    bool ingest_docentes_html(const std::string& matricula, const std::string& html);
    bool ingest_evaluacion_html(const std::string& matricula, const std::string& html);
    bool ingest_solicitud_html(const std::string& matricula, const std::string& tipo, const std::string& html);

    void update_foto_path(const std::string& matricula, const std::string& local_path);

    // Personalización persistente aislada (no altera alumno_perfil ni se sobrescribe al sincronizar).
    bool set_alumno_personalizacion(
        const std::string& matricula,
        const std::string& custom_nombre,
        const std::string& custom_foto_path
    );
    void clear_alumno_personalizacion(const std::string& matricula);

    // Lecturas JSON compactas para la UI Kotlin.
    std::string get_dashboard_json(const std::string& matricula);
    std::string get_calificaciones_json(const std::string& matricula, int semestre_filter = 0);
    std::string get_materias_json(const std::string& matricula);
    std::string get_pagos_json(const std::string& matricula);
    std::string get_docentes_json(const std::string& matricula);
    std::string get_seccion_estado_json(const std::string& matricula, const std::string& seccion);
    std::string get_sync_status_json();

    // Limpiar sesión de un alumno o todo el caché académico.
    void clear_academic_data(const std::string& matricula);

    // Récords de los 3 juegos.
    int get_high_score(const std::string& game_id);
    bool submit_score(const std::string& game_id, int score, const std::string& extra_json = "{}");
    std::string get_game_stats_json(const std::string& game_id);

private:
    bool exec_sql(const char* sql);
    bool create_schema();
    bool table_has_column(const char* table_name, const char* col_name);
    std::string get_stored_hash(const std::string& matricula, const std::string& seccion);
    void upsert_sync_meta(
        const std::string& matricula,
        const std::string& seccion,
        const std::string& hash,
        const std::string& status,
        bool update_epoch = true
    );
    static int64_t now_epoch();

    mutable std::mutex mutex_;
    sqlite3* db_ = nullptr;
};

} // namespace cobaem::db
