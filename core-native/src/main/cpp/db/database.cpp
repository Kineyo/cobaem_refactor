#include "db/database.hpp"

#include "sqlite3.h"

#include <chrono>
#include <cstdio>
#include <iomanip>
#include <sstream>
#include <vector>

namespace cobaem::db {

namespace {

using cobaem::parsers::json_escape;

void bind_text(sqlite3_stmt* stmt, int idx, const std::string& val) {
    sqlite3_bind_text(stmt, idx, val.c_str(), static_cast<int>(val.size()), SQLITE_TRANSIENT);
}

void bind_opt_double(sqlite3_stmt* stmt, int idx, const std::optional<double>& val) {
    if (val.has_value()) {
        sqlite3_bind_double(stmt, idx, *val);
    } else {
        sqlite3_bind_null(stmt, idx);
    }
}

std::string col_text(sqlite3_stmt* stmt, int idx) {
    const unsigned char* txt = sqlite3_column_text(stmt, idx);
    if (!txt) return "";
    return reinterpret_cast<const char*>(txt);
}

std::optional<double> col_opt_double(sqlite3_stmt* stmt, int idx) {
    if (sqlite3_column_type(stmt, idx) == SQLITE_NULL) return std::nullopt;
    return sqlite3_column_double(stmt, idx);
}

std::string format_opt_double_json(const std::optional<double>& val) {
    if (!val.has_value()) return "null";
    char buf[32];
    std::snprintf(buf, sizeof(buf), "%.2f", *val);
    return buf;
}

std::string format_opt_int_json(const std::optional<int>& val) {
    if (!val.has_value()) return "null";
    return std::to_string(*val);
}

} // namespace

OfflineDatabase::~OfflineDatabase() {
    close();
}

int64_t OfflineDatabase::now_epoch() {
    auto now = std::chrono::system_clock::now();
    return std::chrono::duration_cast<std::chrono::seconds>(now.time_since_epoch()).count();
}

bool OfflineDatabase::init(const std::string& db_path) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (db_) {
        sqlite3_close(db_);
        db_ = nullptr;
    }
    int rc = sqlite3_open_v2(
        db_path.c_str(),
        &db_,
        SQLITE_OPEN_READWRITE | SQLITE_OPEN_CREATE | SQLITE_OPEN_FULLMUTEX,
        nullptr
    );
    if (rc != SQLITE_OK) {
        if (db_) {
            sqlite3_close(db_);
            db_ = nullptr;
        }
        return false;
    }
    exec_sql("PRAGMA journal_mode=WAL;");
    exec_sql("PRAGMA synchronous=NORMAL;");
    exec_sql("PRAGMA foreign_keys=ON;");
    return create_schema();
}

void OfflineDatabase::close() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (db_) {
        sqlite3_close(db_);
        db_ = nullptr;
    }
}

bool OfflineDatabase::is_open() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return db_ != nullptr;
}

bool OfflineDatabase::exec_sql(const char* sql) {
    if (!db_) return false;
    char* err = nullptr;
    int rc = sqlite3_exec(db_, sql, nullptr, nullptr, &err);
    if (err) sqlite3_free(err);
    return rc == SQLITE_OK;
}

bool OfflineDatabase::table_has_column(const char* table_name, const char* col_name) {
    if (!db_) return false;
    std::string sql = std::string("PRAGMA table_info(") + table_name + ");";
    sqlite3_stmt* stmt = nullptr;
    bool found = false;
    if (sqlite3_prepare_v2(db_, sql.c_str(), -1, &stmt, nullptr) == SQLITE_OK) {
        while (sqlite3_step(stmt) == SQLITE_ROW) {
            if (col_text(stmt, 1) == col_name) {
                found = true;
                break;
            }
        }
        sqlite3_finalize(stmt);
    }
    return found;
}

bool OfflineDatabase::create_schema() {
    int user_version = 0;
    {
        sqlite3_stmt* stmt = nullptr;
        if (sqlite3_prepare_v2(db_, "PRAGMA user_version;", -1, &stmt, nullptr) == SQLITE_OK) {
            if (sqlite3_step(stmt) == SQLITE_ROW) {
                user_version = sqlite3_column_int(stmt, 0);
            }
            sqlite3_finalize(stmt);
        }
    }

    const char* schema = R"SQL(
        CREATE TABLE IF NOT EXISTS alumno_perfil (
            matricula TEXT PRIMARY KEY,
            id_alumno TEXT,
            nombre_completo TEXT,
            estado TEXT,
            inscrito TEXT,
            capacitacion TEXT,
            semestre TEXT,
            grupo_actual TEXT,
            plantel TEXT,
            foto_local_path TEXT,
            updated_at INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS calificaciones (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            matricula TEXT NOT NULL,
            semestre INTEGER NOT NULL,
            materia_id TEXT NOT NULL,
            materia TEXT NOT NULL,
            p1 REAL,
            p2 REAL,
            trabajo_final REAL,
            requiere_tf INTEGER NOT NULL DEFAULT 0,
            aplica_tf_sumado INTEGER NOT NULL DEFAULT 0,
            promedio_parcial REAL,
            final_calculado REAL,
            final_oficial TEXT,
            r1 TEXT,
            r2 TEXT,
            r3 TEXT,
            periodo TEXT,
            UNIQUE(matricula, semestre, materia_id, periodo)
        );

        CREATE TABLE IF NOT EXISTS materias (
            matricula TEXT NOT NULL,
            numero INTEGER NOT NULL,
            nombre TEXT NOT NULL,
            semestre INTEGER,
            clave TEXT,
            materia_id TEXT NOT NULL,
            tipo TEXT,
            PRIMARY KEY (matricula, materia_id)
        );

        CREATE TABLE IF NOT EXISTS pagos (
            matricula TEXT NOT NULL,
            row_index INTEGER NOT NULL,
            fecha_vigencia TEXT,
            periodo TEXT,
            referencia TEXT,
            total TEXT,
            concepto TEXT,
            materia TEXT,
            detalle TEXT,
            detalle_link TEXT,
            PRIMARY KEY (matricula, row_index)
        );

        CREATE TABLE IF NOT EXISTS docentes (
            matricula TEXT NOT NULL,
            numero INTEGER NOT NULL,
            docente TEXT,
            materia TEXT NOT NULL,
            semestre TEXT,
            PRIMARY KEY (matricula, numero, materia)
        );

        CREATE TABLE IF NOT EXISTS seccion_estado (
            seccion TEXT NOT NULL,
            matricula TEXT NOT NULL,
            titulo TEXT,
            mensaje TEXT,
            manual_url TEXT,
            action_endpoint TEXT,
            items_json TEXT NOT NULL DEFAULT '[]',
            updated_at INTEGER NOT NULL,
            PRIMARY KEY (seccion, matricula)
        );

        CREATE TABLE IF NOT EXISTS sync_meta (
            matricula TEXT NOT NULL,
            seccion TEXT NOT NULL,
            last_sync_epoch INTEGER NOT NULL,
            content_hash TEXT NOT NULL,
            last_status TEXT,
            PRIMARY KEY (matricula, seccion)
        );

        CREATE TABLE IF NOT EXISTS alumno_personalizacion (
            matricula TEXT PRIMARY KEY,
            custom_nombre TEXT NOT NULL DEFAULT '',
            custom_foto_path TEXT NOT NULL DEFAULT '',
            updated_at INTEGER NOT NULL
        );

        CREATE TABLE IF NOT EXISTS game_highscores (
            game_id TEXT PRIMARY KEY,
            best_score INTEGER NOT NULL DEFAULT 0,
            extra_json TEXT NOT NULL DEFAULT '{}',
            updated_at INTEGER NOT NULL
        );
    )SQL";
    if (!exec_sql(schema)) return false;

    if (user_version < 2) {
        exec_sql("BEGIN TRANSACTION;");
        bool ok = true;
        if (!table_has_column("seccion_estado", "items_json")) {
            ok = ok && exec_sql("ALTER TABLE seccion_estado ADD COLUMN items_json TEXT NOT NULL DEFAULT '[]';");
        }
        if (!table_has_column("sync_meta", "matricula")) {
            ok = ok && exec_sql("DROP TABLE sync_meta;");
            ok = ok && exec_sql(R"SQL(
                CREATE TABLE sync_meta (
                    matricula TEXT NOT NULL,
                    seccion TEXT NOT NULL,
                    last_sync_epoch INTEGER NOT NULL,
                    content_hash TEXT NOT NULL,
                    last_status TEXT,
                    PRIMARY KEY (matricula, seccion)
                );
            )SQL");
        }
        ok = ok && exec_sql("PRAGMA user_version = 2;");
        if (ok) {
            exec_sql("COMMIT;");
        } else {
            exec_sql("ROLLBACK;");
            return false;
        }
    }
    return true;
}

std::string OfflineDatabase::get_stored_hash(const std::string& matricula, const std::string& seccion) {
    if (!db_) return "";
    sqlite3_stmt* stmt = nullptr;
    const char* sql = "SELECT content_hash FROM sync_meta WHERE matricula = ? AND seccion = ?;";
    std::string hash;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        bind_text(stmt, 2, seccion);
        if (sqlite3_step(stmt) == SQLITE_ROW) {
            hash = col_text(stmt, 0);
        }
        sqlite3_finalize(stmt);
    }
    return hash;
}

void OfflineDatabase::upsert_sync_meta(
    const std::string& matricula,
    const std::string& seccion,
    const std::string& hash,
    const std::string& status,
    bool update_epoch
) {
    if (!db_ || matricula.empty()) return;
    int64_t epoch = update_epoch ? now_epoch() : 0;
    sqlite3_stmt* stmt = nullptr;
    const char* sql = update_epoch
        ? R"SQL(
            INSERT INTO sync_meta(matricula, seccion, last_sync_epoch, content_hash, last_status)
            VALUES(?, ?, ?, ?, ?)
            ON CONFLICT(matricula, seccion) DO UPDATE SET
                last_sync_epoch = excluded.last_sync_epoch,
                content_hash = excluded.content_hash,
                last_status = excluded.last_status;
        )SQL"
        : R"SQL(
            INSERT INTO sync_meta(matricula, seccion, last_sync_epoch, content_hash, last_status)
            VALUES(?, ?, 0, ?, ?)
            ON CONFLICT(matricula, seccion) DO UPDATE SET
                content_hash = excluded.content_hash,
                last_status = excluded.last_status;
        )SQL";
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        bind_text(stmt, 2, seccion);
        if (update_epoch) {
            sqlite3_bind_int64(stmt, 3, epoch);
            bind_text(stmt, 4, hash);
            bind_text(stmt, 5, status);
        } else {
            bind_text(stmt, 3, hash);
            bind_text(stmt, 4, status);
        }
        sqlite3_step(stmt);
        sqlite3_finalize(stmt);
    }
}

int64_t OfflineDatabase::last_sync_epoch(const std::string& matricula, const std::string& seccion) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_ || matricula.empty()) return 0;
    sqlite3_stmt* stmt = nullptr;
    int64_t epoch = 0;
    if (sqlite3_prepare_v2(db_, "SELECT last_sync_epoch FROM sync_meta WHERE matricula = ? AND seccion = ?;", -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        bind_text(stmt, 2, seccion);
        if (sqlite3_step(stmt) == SQLITE_ROW) {
            epoch = sqlite3_column_int64(stmt, 0);
        }
        sqlite3_finalize(stmt);
    }
    return epoch;
}

bool OfflineDatabase::should_sync(const std::string& matricula, const std::string& seccion, int64_t max_age_seconds) {
    int64_t last = last_sync_epoch(matricula, seccion);
    if (last <= 0) return true;
    return (now_epoch() - last) >= max_age_seconds;
}

namespace {

bool is_error_or_login_html(const std::string& html) {
    std::string lower = cobaem::parsers::to_lower_ascii(html);
    return (lower.find("al_matricula") != std::string::npos && lower.find("contrasena") != std::string::npos)
        || lower.find("404 page not found") != std::string::npos
        || lower.find("500 internal server error") != std::string::npos
        || lower.find("a database error occurred") != std::string::npos;
}

bool has_valid_empty_marker(const std::string& html, const char* section_keyword) {
    if (is_error_or_login_html(html)) return false;
    std::string lower = cobaem::parsers::to_lower_ascii(html);
    return lower.find("<table") != std::string::npos
        || lower.find("contact-box") != std::string::npos
        || lower.find("no hay") != std::string::npos
        || lower.find("no se encontr") != std::string::npos
        || lower.find("sin registro") != std::string::npos
        || lower.find("0 registro") != std::string::npos
        || lower.find("ningun") != std::string::npos
        || lower.find(section_keyword) != std::string::npos;
}

} // namespace

bool OfflineDatabase::ingest_dashboard_html(const std::string& matricula_hint, const std::string& html) {
    if (html.empty()) return false;
    // Calcular hash y parsear HTML fuera del mutex_ para no bloquear lecturas UI
    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (!matricula_hint.empty() && get_stored_hash(matricula_hint, "dashboard") == hash) {
            upsert_sync_meta(matricula_hint, "dashboard", hash, "unchanged", true);
            return true;
        }
    }

    auto profile = cobaem::parsers::parse_dashboard_html(html);
    std::string mat = !matricula_hint.empty() ? matricula_hint : profile.matricula;
    if (!profile.valid) {
        std::lock_guard<std::mutex> lock(mutex_);
        if (db_ && !mat.empty()) {
            upsert_sync_meta(mat, "dashboard", "", "invalid_html", false);
        }
        return false;
    }
    if (mat.empty()) return false;

    std::string official_id = !profile.matricula.empty() ? profile.matricula : mat;

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;
    if (get_stored_hash(mat, "dashboard") == hash) {
        upsert_sync_meta(mat, "dashboard", hash, "unchanged", true);
        return true;
    }

    exec_sql("BEGIN TRANSACTION;");
    sqlite3_stmt* stmt = nullptr;
    const char* sql = R"SQL(
        INSERT INTO alumno_perfil(
            matricula, id_alumno, nombre_completo, estado, inscrito,
            capacitacion, semestre, grupo_actual, plantel, updated_at
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(matricula) DO UPDATE SET
            id_alumno = excluded.id_alumno,
            nombre_completo = excluded.nombre_completo,
            estado = excluded.estado,
            inscrito = excluded.inscrito,
            capacitacion = excluded.capacitacion,
            semestre = excluded.semestre,
            grupo_actual = excluded.grupo_actual,
            plantel = excluded.plantel,
            updated_at = excluded.updated_at;
    )SQL";
    bool ok = false;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, mat);
        bind_text(stmt, 2, official_id);
        bind_text(stmt, 3, profile.nombre_completo);
        bind_text(stmt, 4, profile.estado);
        bind_text(stmt, 5, profile.inscrito);
        bind_text(stmt, 6, profile.capacitacion);
        bind_text(stmt, 7, profile.semestre);
        bind_text(stmt, 8, profile.grupo_actual);
        bind_text(stmt, 9, profile.plantel);
        sqlite3_bind_int64(stmt, 10, now_epoch());
        ok = (sqlite3_step(stmt) == SQLITE_DONE);
        sqlite3_finalize(stmt);
    }
    if (ok) {
        upsert_sync_meta(mat, "dashboard", hash, "updated", true);
        exec_sql("COMMIT;");
    } else {
        exec_sql("ROLLBACK;");
    }
    return ok;
}

bool OfflineDatabase::ingest_calificaciones_html(const std::string& matricula, const std::string& html) {
    if (matricula.empty() || html.empty()) return false;

    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (get_stored_hash(matricula, "calificaciones") == hash) {
            upsert_sync_meta(matricula, "calificaciones", hash, "unchanged", true);
            return true;
        }
    }

    auto records = cobaem::parsers::parse_calificaciones_html(html);
    if (records.empty()) {
        std::lock_guard<std::mutex> lock(mutex_);
        if (db_) upsert_sync_meta(matricula, "calificaciones", "", "empty", false);
        return false;
    }

    std::vector<cobaem::domain::ComputedGrade> evaluated;
    evaluated.reserve(records.size());
    for (const auto& rec : records) {
        evaluated.push_back(cobaem::domain::evaluate_grade(rec));
    }

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;

    exec_sql("BEGIN TRANSACTION;");
    sqlite3_stmt* del = nullptr;
    if (sqlite3_prepare_v2(db_, "DELETE FROM calificaciones WHERE matricula = ?;", -1, &del, nullptr) == SQLITE_OK) {
        bind_text(del, 1, matricula);
        sqlite3_step(del);
        sqlite3_finalize(del);
    }

    const char* ins_sql = R"SQL(
        INSERT OR REPLACE INTO calificaciones(
            matricula, semestre, materia_id, materia, p1, p2, trabajo_final,
            requiere_tf, aplica_tf_sumado, promedio_parcial, final_calculado,
            final_oficial, r1, r2, r3, periodo
        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?);
    )SQL";
    sqlite3_stmt* ins = nullptr;
    bool ok = (sqlite3_prepare_v2(db_, ins_sql, -1, &ins, nullptr) == SQLITE_OK);
    if (ok) {
        for (const auto& comp : evaluated) {
            const auto& rec = comp.raw;
            sqlite3_reset(ins);
            bind_text(ins, 1, matricula);
            sqlite3_bind_int(ins, 2, rec.semestre);
            bind_text(ins, 3, rec.materia_id);
            bind_text(ins, 4, rec.materia);
            bind_opt_double(ins, 5, rec.p1);
            bind_opt_double(ins, 6, rec.p2);
            bind_opt_double(ins, 7, rec.trabajo_final); // NULL por defecto si no existe
            sqlite3_bind_int(ins, 8, comp.requiere_tf ? 1 : 0);
            sqlite3_bind_int(ins, 9, comp.aplica_tf_sumado ? 1 : 0);
            bind_opt_double(ins, 10, comp.promedio_parcial);
            bind_opt_double(ins, 11, comp.final_calculado);
            bind_text(ins, 12, rec.final_oficial);
            bind_text(ins, 13, rec.r1);
            bind_text(ins, 14, rec.r2);
            bind_text(ins, 15, rec.r3);
            bind_text(ins, 16, rec.periodo);
            if (sqlite3_step(ins) != SQLITE_DONE) {
                ok = false;
                break;
            }
        }
        sqlite3_finalize(ins);
    }

    if (ok) {
        upsert_sync_meta(matricula, "calificaciones", hash, "updated", true);
        exec_sql("COMMIT;");
    } else {
        exec_sql("ROLLBACK;");
    }
    return ok;
}

bool OfflineDatabase::ingest_materias_html(const std::string& matricula, const std::string& html) {
    if (matricula.empty() || html.empty()) return false;

    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (get_stored_hash(matricula, "materias") == hash) {
            upsert_sync_meta(matricula, "materias", hash, "unchanged", true);
            return true;
        }
    }

    auto records = cobaem::parsers::parse_materias_html(html);
    if (records.empty()) {
        std::lock_guard<std::mutex> lock(mutex_);
        if (db_) upsert_sync_meta(matricula, "materias", "", "empty", false);
        return false;
    }

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;

    exec_sql("BEGIN TRANSACTION;");
    sqlite3_stmt* del = nullptr;
    if (sqlite3_prepare_v2(db_, "DELETE FROM materias WHERE matricula = ?;", -1, &del, nullptr) == SQLITE_OK) {
        bind_text(del, 1, matricula);
        sqlite3_step(del);
        sqlite3_finalize(del);
    }

    sqlite3_stmt* ins = nullptr;
    bool ok = (sqlite3_prepare_v2(
        db_,
        "INSERT OR REPLACE INTO materias(matricula, numero, nombre, semestre, clave, materia_id, tipo) VALUES(?, ?, ?, ?, ?, ?, ?);",
        -1, &ins, nullptr
    ) == SQLITE_OK);
    if (ok) {
        for (const auto& m : records) {
            sqlite3_reset(ins);
            bind_text(ins, 1, matricula);
            sqlite3_bind_int(ins, 2, m.numero);
            bind_text(ins, 3, m.nombre);
            sqlite3_bind_int(ins, 4, m.semestre);
            bind_text(ins, 5, m.clave);
            bind_text(ins, 6, m.materia_id);
            bind_text(ins, 7, m.tipo);
            if (sqlite3_step(ins) != SQLITE_DONE) {
                ok = false;
                break;
            }
        }
        sqlite3_finalize(ins);
    }
    if (ok) {
        upsert_sync_meta(matricula, "materias", hash, "updated", true);
        exec_sql("COMMIT;");
    } else {
        exec_sql("ROLLBACK;");
    }
    return ok;
}

bool OfflineDatabase::ingest_pagos_html(const std::string& matricula, const std::string& html) {
    if (matricula.empty() || html.empty()) return false;

    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (get_stored_hash(matricula, "pagos") == hash) {
            upsert_sync_meta(matricula, "pagos", hash, "unchanged", true);
            return true;
        }
    }

    auto records = cobaem::parsers::parse_pagos_html(html);
    if (records.empty() && !has_valid_empty_marker(html, "pagos")) {
        std::lock_guard<std::mutex> lock(mutex_);
        if (db_) upsert_sync_meta(matricula, "pagos", "", "invalid_html", false);
        return false;
    }

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;

    exec_sql("BEGIN TRANSACTION;");
    sqlite3_stmt* del = nullptr;
    if (sqlite3_prepare_v2(db_, "DELETE FROM pagos WHERE matricula = ?;", -1, &del, nullptr) == SQLITE_OK) {
        bind_text(del, 1, matricula);
        sqlite3_step(del);
        sqlite3_finalize(del);
    }

    sqlite3_stmt* ins = nullptr;
    bool ok = (sqlite3_prepare_v2(
        db_,
        "INSERT OR REPLACE INTO pagos(matricula, row_index, fecha_vigencia, periodo, referencia, total, concepto, materia, detalle, detalle_link) VALUES(?, ?, ?, ?, ?, ?, ?, ?, ?, ?);",
        -1, &ins, nullptr
    ) == SQLITE_OK);
    if (ok) {
        for (const auto& p : records) {
            sqlite3_reset(ins);
            bind_text(ins, 1, matricula);
            sqlite3_bind_int(ins, 2, p.row_index);
            bind_text(ins, 3, p.fecha_vigencia);
            bind_text(ins, 4, p.periodo);
            bind_text(ins, 5, p.referencia);
            bind_text(ins, 6, p.total);
            bind_text(ins, 7, p.concepto);
            bind_text(ins, 8, p.materia);
            bind_text(ins, 9, p.detalle);
            bind_text(ins, 10, p.detalle_link);
            if (sqlite3_step(ins) != SQLITE_DONE) {
                ok = false;
                break;
            }
        }
        sqlite3_finalize(ins);
    }
    if (ok) {
        upsert_sync_meta(matricula, "pagos", hash, records.empty() ? "empty" : "updated", true);
        exec_sql("COMMIT;");
    } else {
        exec_sql("ROLLBACK;");
    }
    return ok;
}

bool OfflineDatabase::ingest_docentes_html(const std::string& matricula, const std::string& html) {
    if (matricula.empty() || html.empty()) return false;

    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (get_stored_hash(matricula, "docentes") == hash) {
            upsert_sync_meta(matricula, "docentes", hash, "unchanged", true);
            return true;
        }
    }

    auto records = cobaem::parsers::parse_docentes_html(html);
    if (records.empty() && !has_valid_empty_marker(html, "docentes")) {
        std::lock_guard<std::mutex> lock(mutex_);
        if (db_) upsert_sync_meta(matricula, "docentes", "", "invalid_html", false);
        return false;
    }

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;

    exec_sql("BEGIN TRANSACTION;");
    sqlite3_stmt* del = nullptr;
    if (sqlite3_prepare_v2(db_, "DELETE FROM docentes WHERE matricula = ?;", -1, &del, nullptr) == SQLITE_OK) {
        bind_text(del, 1, matricula);
        sqlite3_step(del);
        sqlite3_finalize(del);
    }

    sqlite3_stmt* ins = nullptr;
    bool ok = (sqlite3_prepare_v2(
        db_,
        "INSERT OR REPLACE INTO docentes(matricula, numero, docente, materia, semestre) VALUES(?, ?, ?, ?, ?);",
        -1, &ins, nullptr
    ) == SQLITE_OK);
    if (ok) {
        for (const auto& d : records) {
            sqlite3_reset(ins);
            bind_text(ins, 1, matricula);
            sqlite3_bind_int(ins, 2, d.numero);
            bind_text(ins, 3, d.docente);
            bind_text(ins, 4, d.materia);
            bind_text(ins, 5, d.semestre);
            if (sqlite3_step(ins) != SQLITE_DONE) {
                ok = false;
                break;
            }
        }
        sqlite3_finalize(ins);
    }
    if (ok) {
        upsert_sync_meta(matricula, "docentes", hash, records.empty() ? "empty" : "updated", true);
        exec_sql("COMMIT;");
    } else {
        exec_sql("ROLLBACK;");
    }
    return ok;
}

bool OfflineDatabase::ingest_evaluacion_html(const std::string& matricula, const std::string& html) {
    if (matricula.empty() || html.empty()) return false;
    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (get_stored_hash(matricula, "evaluacion_docente") == hash) {
            upsert_sync_meta(matricula, "evaluacion_docente", hash, "unchanged", true);
            return true;
        }
    }
    auto rec = cobaem::parsers::parse_evaluacion_html(html);

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;
    sqlite3_stmt* stmt = nullptr;
    const char* sql = R"SQL(
        INSERT INTO seccion_estado(seccion, matricula, titulo, mensaje, manual_url, action_endpoint, items_json, updated_at)
        VALUES(?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(seccion, matricula) DO UPDATE SET
            titulo = excluded.titulo,
            mensaje = excluded.mensaje,
            manual_url = excluded.manual_url,
            action_endpoint = excluded.action_endpoint,
            items_json = excluded.items_json,
            updated_at = excluded.updated_at;
    )SQL";
    bool ok = false;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, rec.seccion);
        bind_text(stmt, 2, matricula);
        bind_text(stmt, 3, rec.titulo);
        bind_text(stmt, 4, rec.mensaje);
        bind_text(stmt, 5, rec.manual_url);
        bind_text(stmt, 6, rec.action_endpoint);
        bind_text(stmt, 7, rec.items_json.empty() ? "[]" : rec.items_json);
        sqlite3_bind_int64(stmt, 8, now_epoch());
        ok = (sqlite3_step(stmt) == SQLITE_DONE);
        sqlite3_finalize(stmt);
    }
    if (ok) upsert_sync_meta(matricula, "evaluacion_docente", hash, "updated", true);
    return ok;
}

bool OfflineDatabase::ingest_solicitud_html(
    const std::string& matricula,
    const std::string& tipo,
    const std::string& html
) {
    if (matricula.empty() || html.empty()) return false;
    std::string seccion = "solicitud_" + tipo;
    std::string hash = cobaem::parsers::fnv1a64_hex(html);
    {
        std::lock_guard<std::mutex> lock(mutex_);
        if (!db_) return false;
        if (get_stored_hash(matricula, seccion) == hash) {
            upsert_sync_meta(matricula, seccion, hash, "unchanged", true);
            return true;
        }
    }
    auto rec = cobaem::parsers::parse_solicitud_html(html, tipo);

    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return false;
    sqlite3_stmt* stmt = nullptr;
    const char* sql = R"SQL(
        INSERT INTO seccion_estado(seccion, matricula, titulo, mensaje, manual_url, action_endpoint, items_json, updated_at)
        VALUES(?, ?, ?, ?, ?, ?, ?, ?)
        ON CONFLICT(seccion, matricula) DO UPDATE SET
            titulo = excluded.titulo,
            mensaje = excluded.mensaje,
            manual_url = excluded.manual_url,
            action_endpoint = excluded.action_endpoint,
            items_json = excluded.items_json,
            updated_at = excluded.updated_at;
    )SQL";
    bool ok = false;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, rec.seccion);
        bind_text(stmt, 2, matricula);
        bind_text(stmt, 3, rec.titulo);
        bind_text(stmt, 4, rec.mensaje);
        bind_text(stmt, 5, rec.manual_url);
        bind_text(stmt, 6, rec.action_endpoint);
        bind_text(stmt, 7, rec.items_json.empty() ? "[]" : rec.items_json);
        sqlite3_bind_int64(stmt, 8, now_epoch());
        ok = (sqlite3_step(stmt) == SQLITE_DONE);
        sqlite3_finalize(stmt);
    }
    if (ok) upsert_sync_meta(matricula, rec.seccion, hash, "updated", true);
    return ok;
}

void OfflineDatabase::update_foto_path(const std::string& matricula, const std::string& local_path) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_ || matricula.empty()) return;
    sqlite3_stmt* stmt = nullptr;
    if (sqlite3_prepare_v2(db_, "UPDATE alumno_perfil SET foto_local_path = ? WHERE matricula = ?;", -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, local_path);
        bind_text(stmt, 2, matricula);
        sqlite3_step(stmt);
        sqlite3_finalize(stmt);
    }
}

bool OfflineDatabase::set_alumno_personalizacion(
    const std::string& matricula,
    const std::string& custom_nombre,
    const std::string& custom_foto_path
) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_ || matricula.empty()) return false;
    sqlite3_stmt* stmt = nullptr;
    const char* sql = R"SQL(
        INSERT INTO alumno_personalizacion(matricula, custom_nombre, custom_foto_path, updated_at)
        VALUES(?, ?, ?, ?)
        ON CONFLICT(matricula) DO UPDATE SET
            custom_nombre = excluded.custom_nombre,
            custom_foto_path = excluded.custom_foto_path,
            updated_at = excluded.updated_at;
    )SQL";
    bool ok = false;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        bind_text(stmt, 2, custom_nombre);
        bind_text(stmt, 3, custom_foto_path);
        sqlite3_bind_int64(stmt, 4, now_epoch());
        ok = (sqlite3_step(stmt) == SQLITE_DONE);
        sqlite3_finalize(stmt);
    }
    return ok;
}

void OfflineDatabase::clear_alumno_personalizacion(const std::string& matricula) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return;
    if (matricula.empty()) {
        exec_sql("DELETE FROM alumno_personalizacion;");
        return;
    }
    sqlite3_stmt* stmt = nullptr;
    if (sqlite3_prepare_v2(db_, "DELETE FROM alumno_personalizacion WHERE matricula = ?;", -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        sqlite3_step(stmt);
        sqlite3_finalize(stmt);
    }
}

std::string OfflineDatabase::get_dashboard_json(const std::string& matricula) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "{}";
    sqlite3_stmt* stmt = nullptr;
    const char* sql = R"SQL(
        SELECT a.matricula, a.nombre_completo, a.estado, a.inscrito, a.capacitacion,
               a.semestre, a.grupo_actual, a.plantel, a.foto_local_path, a.updated_at,
               COALESCE(p.custom_nombre, ''), COALESCE(p.custom_foto_path, '')
        FROM alumno_perfil a
        LEFT JOIN alumno_personalizacion p ON p.matricula = a.matricula
        WHERE a.matricula = ? LIMIT 1;
    )SQL";
    std::ostringstream oss;
    oss << "{";
    bool found = false;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        if (sqlite3_step(stmt) == SQLITE_ROW) {
            found = true;
            std::string official_name = col_text(stmt, 1);
            std::string official_foto = col_text(stmt, 8);
            std::string custom_name = col_text(stmt, 10);
            std::string custom_foto = col_text(stmt, 11);
            std::string display_name = !custom_name.empty() ? custom_name : official_name;
            std::string effective_foto = !custom_foto.empty() ? custom_foto : official_foto;

            oss << "\"matricula\":\"" << json_escape(col_text(stmt, 0)) << "\","
                << "\"nombreCompleto\":\"" << json_escape(official_name) << "\","
                << "\"customNombre\":\"" << json_escape(custom_name) << "\","
                << "\"nombreMostrado\":\"" << json_escape(display_name) << "\","
                << "\"estado\":\"" << json_escape(col_text(stmt, 2)) << "\","
                << "\"inscrito\":\"" << json_escape(col_text(stmt, 3)) << "\","
                << "\"capacitacion\":\"" << json_escape(col_text(stmt, 4)) << "\","
                << "\"semestre\":\"" << json_escape(col_text(stmt, 5)) << "\","
                << "\"grupoActual\":\"" << json_escape(col_text(stmt, 6)) << "\","
                << "\"plantel\":\"" << json_escape(col_text(stmt, 7)) << "\","
                << "\"fotoLocalPath\":\"" << json_escape(official_foto) << "\","
                << "\"customFotoPath\":\"" << json_escape(custom_foto) << "\","
                << "\"fotoEfectivaPath\":\"" << json_escape(effective_foto) << "\","
                << "\"updatedAt\":" << sqlite3_column_int64(stmt, 9) << ","
                << "\"valid\":true";
        }
        sqlite3_finalize(stmt);
    }
    if (!found) oss << "\"valid\":false";
    oss << "}";
    return oss.str();
}

std::string OfflineDatabase::get_calificaciones_json(const std::string& matricula, int semestre_filter) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "{\"summary\":{},\"items\":[]}";

    const char* sql = (semestre_filter > 0)
        ? "SELECT semestre, materia_id, materia, p1, p2, trabajo_final, final_oficial, r1, r2, r3, periodo FROM calificaciones WHERE matricula = ? AND semestre = ? ORDER BY semestre DESC, materia ASC;"
        : "SELECT semestre, materia_id, materia, p1, p2, trabajo_final, final_oficial, r1, r2, r3, periodo FROM calificaciones WHERE matricula = ? ORDER BY semestre DESC, materia ASC;";

    std::vector<cobaem::domain::ComputedGrade> computed;
    sqlite3_stmt* stmt = nullptr;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        if (semestre_filter > 0) sqlite3_bind_int(stmt, 2, semestre_filter);
        while (sqlite3_step(stmt) == SQLITE_ROW) {
            cobaem::domain::GradeRecord r;
            r.semestre = sqlite3_column_int(stmt, 0);
            r.materia_id = col_text(stmt, 1);
            r.materia = col_text(stmt, 2);
            r.p1 = col_opt_double(stmt, 3);
            r.p2 = col_opt_double(stmt, 4);
            r.trabajo_final = col_opt_double(stmt, 5);
            r.final_oficial = col_text(stmt, 6);
            r.r1 = col_text(stmt, 7);
            r.r2 = col_text(stmt, 8);
            r.r3 = col_text(stmt, 9);
            r.periodo = col_text(stmt, 10);
            computed.push_back(cobaem::domain::evaluate_grade(r));
        }
        sqlite3_finalize(stmt);
    }

    auto summary = cobaem::domain::summarize_grades(computed);
    char avg_buf[32];
    std::snprintf(avg_buf, sizeof(avg_buf), "%.2f", summary.promedio_general);

    std::ostringstream oss;
    oss << "{\"summary\":{"
        << "\"totalMaterias\":" << summary.total_materias << ","
        << "\"conCalificacion\":" << summary.con_calificacion << ","
        << "\"aprobadas\":" << summary.aprobadas << ","
        << "\"elegiblesTf\":" << summary.elegibles_tf << ","
        << "\"conTf\":" << summary.con_tf << ","
        << "\"conRecuperacion\":" << summary.con_recuperacion << ","
        << "\"promedioGeneral\":" << avg_buf << ","
        << "\"porSemestre\":[";

    for (size_t i = 0; i < summary.por_semestre.size(); ++i) {
        if (i > 0) oss << ",";
        const auto& ss = summary.por_semestre[i];
        char s_avg[32];
        std::snprintf(s_avg, sizeof(s_avg), "%.2f", ss.promedio);
        oss << "{\"semestre\":" << ss.semestre
            << ",\"total\":" << ss.total_materias
            << ",\"aprobadas\":" << ss.aprobadas
            << ",\"elegiblesTf\":" << ss.elegibles_tf
            << ",\"promedio\":" << s_avg << "}";
    }
    oss << "]},\"items\":[";

    for (size_t i = 0; i < computed.size(); ++i) {
        if (i > 0) oss << ",";
        const auto& c = computed[i];
        oss << "{"
            << "\"semestre\":" << c.raw.semestre << ","
            << "\"materiaId\":\"" << json_escape(c.raw.materia_id) << "\","
            << "\"materia\":\"" << json_escape(c.raw.materia) << "\","
            << "\"p1\":" << format_opt_double_json(c.raw.p1) << ","
            << "\"p2\":" << format_opt_double_json(c.raw.p2) << ","
            << "\"promedioParcial\":" << format_opt_double_json(c.promedio_parcial) << ","
            << "\"trabajoFinal\":" << format_opt_double_json(c.raw.trabajo_final) << ","
            << "\"exento\":" << (c.exento ? "true" : "false") << ","
            << "\"requiereTf\":" << (c.requiere_tf ? "true" : "false") << ","
            << "\"aplicaTfSumado\":" << (c.aplica_tf_sumado ? "true" : "false") << ","
            << "\"finalCalculado\":" << format_opt_double_json(c.final_calculado) << ","
            << "\"finalRedondeado\":" << format_opt_int_json(c.final_redondeado) << ","
            << "\"finalOficial\":\"" << json_escape(c.raw.final_oficial) << "\","
            << "\"r1\":\"" << json_escape(c.raw.r1) << "\","
            << "\"r2\":\"" << json_escape(c.raw.r2) << "\","
            << "\"r3\":\"" << json_escape(c.raw.r3) << "\","
            << "\"periodo\":\"" << json_escape(c.raw.periodo) << "\","
            << "\"enRecuperacion\":" << (c.en_recuperacion ? "true" : "false")
            << "}";
    }
    oss << "]}";
    return oss.str();
}

std::string OfflineDatabase::get_materias_json(const std::string& matricula) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "[]";
    sqlite3_stmt* stmt = nullptr;
    std::ostringstream oss;
    oss << "[";
    bool first = true;
    const char* sql = "SELECT numero, nombre, semestre, clave, materia_id, tipo FROM materias WHERE matricula = ? ORDER BY numero ASC;";
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        while (sqlite3_step(stmt) == SQLITE_ROW) {
            if (!first) oss << ",";
            first = false;
            oss << "{"
                << "\"numero\":" << sqlite3_column_int(stmt, 0) << ","
                << "\"nombre\":\"" << json_escape(col_text(stmt, 1)) << "\","
                << "\"semestre\":" << sqlite3_column_int(stmt, 2) << ","
                << "\"clave\":\"" << json_escape(col_text(stmt, 3)) << "\","
                << "\"materiaId\":\"" << json_escape(col_text(stmt, 4)) << "\","
                << "\"tipo\":\"" << json_escape(col_text(stmt, 5)) << "\""
                << "}";
        }
        sqlite3_finalize(stmt);
    }
    oss << "]";
    return oss.str();
}

std::string OfflineDatabase::get_pagos_json(const std::string& matricula) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "[]";
    sqlite3_stmt* stmt = nullptr;
    std::ostringstream oss;
    oss << "[";
    bool first = true;
    const char* sql = "SELECT fecha_vigencia, periodo, referencia, total, concepto, materia, detalle, detalle_link FROM pagos WHERE matricula = ? ORDER BY row_index ASC;";
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        while (sqlite3_step(stmt) == SQLITE_ROW) {
            if (!first) oss << ",";
            first = false;
            oss << "{"
                << "\"fechaVigencia\":\"" << json_escape(col_text(stmt, 0)) << "\","
                << "\"periodo\":\"" << json_escape(col_text(stmt, 1)) << "\","
                << "\"referencia\":\"" << json_escape(col_text(stmt, 2)) << "\","
                << "\"total\":\"" << json_escape(col_text(stmt, 3)) << "\","
                << "\"concepto\":\"" << json_escape(col_text(stmt, 4)) << "\","
                << "\"materia\":\"" << json_escape(col_text(stmt, 5)) << "\","
                << "\"detalle\":\"" << json_escape(col_text(stmt, 6)) << "\","
                << "\"detalleLink\":\"" << json_escape(col_text(stmt, 7)) << "\""
                << "}";
        }
        sqlite3_finalize(stmt);
    }
    oss << "]";
    return oss.str();
}

std::string OfflineDatabase::get_docentes_json(const std::string& matricula) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "[]";
    sqlite3_stmt* stmt = nullptr;
    std::ostringstream oss;
    oss << "[";
    bool first = true;
    const char* sql = "SELECT numero, docente, materia, semestre FROM docentes WHERE matricula = ? ORDER BY numero ASC;";
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        while (sqlite3_step(stmt) == SQLITE_ROW) {
            if (!first) oss << ",";
            first = false;
            oss << "{"
                << "\"numero\":" << sqlite3_column_int(stmt, 0) << ","
                << "\"docente\":\"" << json_escape(col_text(stmt, 1)) << "\","
                << "\"materia\":\"" << json_escape(col_text(stmt, 2)) << "\","
                << "\"semestre\":\"" << json_escape(col_text(stmt, 3)) << "\""
                << "}";
        }
        sqlite3_finalize(stmt);
    }
    oss << "]";
    return oss.str();
}

std::string OfflineDatabase::get_seccion_estado_json(const std::string& matricula, const std::string& seccion) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "{}";
    sqlite3_stmt* stmt = nullptr;
    std::ostringstream oss;
    oss << "{";
    bool found = false;
    const char* sql = "SELECT titulo, mensaje, manual_url, action_endpoint, items_json, updated_at FROM seccion_estado WHERE matricula = ? AND seccion = ? LIMIT 1;";
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, matricula);
        bind_text(stmt, 2, seccion);
        if (sqlite3_step(stmt) == SQLITE_ROW) {
            found = true;
            std::string items = col_text(stmt, 4);
            if (items.empty()) items = "[]";
            oss << "\"found\":true,"
                << "\"titulo\":\"" << json_escape(col_text(stmt, 0)) << "\","
                << "\"mensaje\":\"" << json_escape(col_text(stmt, 1)) << "\","
                << "\"manualUrl\":\"" << json_escape(col_text(stmt, 2)) << "\","
                << "\"actionEndpoint\":\"" << json_escape(col_text(stmt, 3)) << "\","
                << "\"items\":" << items << ","
                << "\"updatedAt\":" << sqlite3_column_int64(stmt, 5);
        }
        sqlite3_finalize(stmt);
    }
    if (!found) oss << "\"found\":false,\"items\":[]";
    oss << "}";
    return oss.str();
}

std::string OfflineDatabase::get_sync_status_json() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "{}";
    sqlite3_stmt* stmt = nullptr;
    std::ostringstream oss;
    oss << "{";
    bool first = true;
    if (sqlite3_prepare_v2(db_, "SELECT matricula, seccion, last_sync_epoch, last_status FROM sync_meta;", -1, &stmt, nullptr) == SQLITE_OK) {
        while (sqlite3_step(stmt) == SQLITE_ROW) {
            if (!first) oss << ",";
            first = false;
            std::string key = col_text(stmt, 0) + ":" + col_text(stmt, 1);
            oss << "\"" << json_escape(key) << "\":{"
                << "\"matricula\":\"" << json_escape(col_text(stmt, 0)) << "\","
                << "\"seccion\":\"" << json_escape(col_text(stmt, 1)) << "\","
                << "\"lastSync\":" << sqlite3_column_int64(stmt, 2) << ","
                << "\"status\":\"" << json_escape(col_text(stmt, 3)) << "\"}";
        }
        sqlite3_finalize(stmt);
    }
    oss << "}";
    return oss.str();
}

void OfflineDatabase::clear_academic_data(const std::string& matricula) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return;
    exec_sql("BEGIN TRANSACTION;");
    if (matricula.empty()) {
        exec_sql("DELETE FROM alumno_perfil;");
        exec_sql("DELETE FROM calificaciones;");
        exec_sql("DELETE FROM materias;");
        exec_sql("DELETE FROM pagos;");
        exec_sql("DELETE FROM docentes;");
        exec_sql("DELETE FROM seccion_estado;");
        exec_sql("DELETE FROM sync_meta;");
    } else {
        for (const char* tbl : {"alumno_perfil", "calificaciones", "materias", "pagos", "docentes", "seccion_estado", "sync_meta"}) {
            sqlite3_stmt* stmt = nullptr;
            std::string sql = std::string("DELETE FROM ") + tbl + " WHERE matricula = ?;";
            if (sqlite3_prepare_v2(db_, sql.c_str(), -1, &stmt, nullptr) == SQLITE_OK) {
                bind_text(stmt, 1, matricula);
                sqlite3_step(stmt);
                sqlite3_finalize(stmt);
            }
        }
    }
    exec_sql("COMMIT;");
}

int OfflineDatabase::get_high_score(const std::string& game_id) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return 0;
    sqlite3_stmt* stmt = nullptr;
    int best = 0;
    if (sqlite3_prepare_v2(db_, "SELECT best_score FROM game_highscores WHERE game_id = ?;", -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, game_id);
        if (sqlite3_step(stmt) == SQLITE_ROW) {
            best = sqlite3_column_int(stmt, 0);
        }
        sqlite3_finalize(stmt);
    }
    return best;
}

bool OfflineDatabase::submit_score(const std::string& game_id, int score, const std::string& extra_json) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_ || game_id.empty()) return false;
    sqlite3_stmt* stmt = nullptr;
    const char* sql = R"SQL(
        INSERT INTO game_highscores(game_id, best_score, extra_json, updated_at)
        VALUES(?, ?, ?, ?)
        ON CONFLICT(game_id) DO UPDATE SET
            best_score = CASE WHEN excluded.best_score > game_highscores.best_score THEN excluded.best_score ELSE game_highscores.best_score END,
            extra_json = excluded.extra_json,
            updated_at = excluded.updated_at;
    )SQL";
    bool ok = false;
    if (sqlite3_prepare_v2(db_, sql, -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, game_id);
        sqlite3_bind_int(stmt, 2, score);
        bind_text(stmt, 3, extra_json);
        sqlite3_bind_int64(stmt, 4, now_epoch());
        ok = (sqlite3_step(stmt) == SQLITE_DONE);
        sqlite3_finalize(stmt);
    }
    return ok;
}

std::string OfflineDatabase::get_game_stats_json(const std::string& game_id) {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!db_) return "{\"bestScore\":0,\"extra\":{}}";
    sqlite3_stmt* stmt = nullptr;
    std::ostringstream oss;
    oss << "{";
    bool found = false;
    if (sqlite3_prepare_v2(db_, "SELECT best_score, extra_json, updated_at FROM game_highscores WHERE game_id = ?;", -1, &stmt, nullptr) == SQLITE_OK) {
        bind_text(stmt, 1, game_id);
        if (sqlite3_step(stmt) == SQLITE_ROW) {
            found = true;
            std::string extra = col_text(stmt, 1);
            if (extra.empty()) extra = "{}";
            oss << "\"bestScore\":" << sqlite3_column_int(stmt, 0) << ","
                << "\"extra\":" << extra << ","
                << "\"updatedAt\":" << sqlite3_column_int64(stmt, 2);
        }
        sqlite3_finalize(stmt);
    }
    if (!found) oss << "\"bestScore\":0,\"extra\":{},\"updatedAt\":0";
    oss << "}";
    return oss.str();
}

} // namespace cobaem::db
