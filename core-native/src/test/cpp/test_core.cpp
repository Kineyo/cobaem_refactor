#include <cassert>
#include <cmath>
#include <cstdio>
#include <fstream>
#include <iostream>
#include <sstream>
#include <string>

#include "db/database.hpp"
#include "domain/grade_calculator.hpp"
#include "games/game_engines.hpp"
#include "parsers/siades_parser.hpp"
#include "sqlite3.h"

using namespace cobaem;

static bool approx(double a, double b, double eps = 1e-6) {
    return std::fabs(a - b) < eps;
}

int main() {
    // 1. Pruebas de fórmula de calificaciones
    {
        domain::GradeRecord r1{1, "101", "Materia A", 6.4, 6.0, std::nullopt, "", "", "", "", "26-1"};
        auto c1 = domain::evaluate_grade(r1);
        assert(c1.promedio_parcial.has_value() && approx(*c1.promedio_parcial, 6.2));
        assert(!c1.exento);
        assert(c1.requiere_tf);
        assert(!c1.aplica_tf_sumado);
        assert(!c1.raw.trabajo_final.has_value());

        // Con TF sumado aparte
        domain::GradeRecord r2{1, "102", "Materia B", 8.0, 7.7, 0.7, "9", "", "", "", "26-1"};
        auto c2 = domain::evaluate_grade(r2);
        assert(c2.promedio_parcial.has_value() && approx(*c2.promedio_parcial, 7.85));
        assert(c2.requiere_tf);
        assert(c2.aplica_tf_sumado);
        assert(c2.final_calculado.has_value() && approx(*c2.final_calculado, 8.55));
        assert(c2.final_redondeado.has_value() && *c2.final_redondeado == 9);

        // Exento >= 8.0 sin TF
        domain::GradeRecord r3{2, "201", "Materia C", 8.5, 9.0, std::nullopt, "9", "", "", "", "26-2"};
        auto c3 = domain::evaluate_grade(r3);
        assert(c3.exento);
        assert(!c3.requiere_tf);
        assert(!c3.aplica_tf_sumado);
        assert(c3.final_redondeado.has_value() && *c3.final_redondeado == 9);

        // Reprobado < 6.0 sin recuperación aplicada en ordinario
        domain::GradeRecord r4{2, "202", "Materia D", 4.5, 5.0, std::nullopt, "5", "6", "", "", "26-2"};
        auto c4 = domain::evaluate_grade(r4);
        assert(!c4.exento);
        assert(!c4.requiere_tf);
        assert(c4.en_recuperacion);
        assert(c4.final_redondeado.has_value() && *c4.final_redondeado == 5);

        // Acotar final_calculado <= 10.0 cuando promedio + TF supera 10
        domain::GradeRecord r5{2, "203", "Materia E", 9.5, 9.5, 1.0, "", "", "", "", "26-2"};
        auto c5 = domain::evaluate_grade(r5);
        assert(c5.final_calculado.has_value() && approx(*c5.final_calculado, 10.0));
        assert(c5.final_redondeado.has_value() && *c5.final_redondeado == 10);

        // Resumen usa última recuperación válida (R1/R2/R3) si ordinario < 6.0
        domain::GradeRecord r6{2, "204", "Materia F", 4.0, 5.0, std::nullopt, "5", "7", "8", "", "26-2"};
        auto sum = domain::summarize_grades({c3, c5, domain::evaluate_grade(r6)});
        // c3=9, c5=10, r6 recuperada=8 -> promedio = 9.0, 3 aprobadas
        assert(sum.con_calificacion == 3);
        assert(sum.aprobadas == 3);
        assert(approx(sum.promedio_general, 9.0));
    }

    // 2. Pruebas de parseo HTML sintético (sin datos personales)
    {
        std::string dash_html = R"(
            <div><h3>Nombre completo</h3><h3>ESTUDIANTE DEMO</h3>
            <h3>No. Cuenta</h3><h3>000000000001</h3>
            <h3>Estado</h3><h3>REG</h3>
            <h3>Inscrito</h3><h3>SI</h3>
            <h3>Capacitación</h3><h3>INFORMATICA</h3>
            <h3>Semestre</h3><h3>5</h3>
            <h3>Grupo Actual</h3><h3>26-2 501 Matutino</h3>
            <h3>Plantel</h3><h3>01 Demo</h3></div>
        )";
        auto p = parsers::parse_dashboard_html(dash_html);
        assert(p.valid);
        assert(p.nombre_completo == "ESTUDIANTE DEMO");
        assert(p.matricula == "000000000001");
        assert(p.semestre == "5");
        assert(p.plantel == "01 Demo");

        std::string calif_html = R"(
            <table><thead><tr>
              <th>Semestre</th><th>ID</th><th>Materia</th><th>P1</th><th>P2</th>
              <th>Trabajo F.</th><th>Final</th><th>R1</th><th>R2</th><th>R3</th><th>Periodo</th>
            </tr></thead><tbody>
              <tr><td>1</td><td>1001</td><td>Matem&aacute;ticas I</td><td>6.3</td><td>6.1</td><td>0.4</td><td>7</td><td></td><td></td><td></td><td>24-2</td></tr>
              <tr><td>1</td><td>1002</td><td>Ingl&eacute;s I</td><td>7.0</td><td>7.4</td><td></td><td></td><td></td><td></td><td></td><td>24-2</td></tr>
              <tr><td>2</td><td>1003</td><td>Historia</td><td>9.0</td><td>8.6</td><td></td><td>9</td><td></td><td></td><td></td><td>25-1</td></tr>
            </tbody></table>
        )";
        auto grades = parsers::parse_calificaciones_html(calif_html);
        assert(grades.size() == 3);
        assert(grades[0].materia == "Matemáticas I");
        assert(grades[0].trabajo_final.has_value() && approx(*grades[0].trabajo_final, 0.4));
        assert(!grades[1].trabajo_final.has_value());
        assert(grades[2].final_oficial == "9");

        std::string pagos_html = R"(
            <table><thead><tr>
              <th>Fecha Vigencia</th><th>Periodo</th><th>Referencia</th><th>Total</th><th>Concepto</th><th>Materia</th><th>Det</th>
            </tr></thead><tbody>
              <tr><td>2026-09-01</td><td>26-2</td><td>REF123</td><td>$500.00</td><td>Reinscripción</td><td>-</td><td><a href="https://example.edu/recibo/1">Ver</a></td></tr>
            </tbody></table>
        )";
        auto pagos = parsers::parse_pagos_html(pagos_html);
        assert(pagos.size() == 1);
        assert(pagos[0].detalle_link == "https://example.edu/recibo/1");

        // Encabezados "Trabajo Final" vs "Final" sin colisión y acentos UTF-8 en mayúsculas
        std::string tf_col_html = R"(
            <table><thead><tr>
              <th>SEMESTRE</th><th>ID</th><th>MATERIA</th><th>P1</th><th>P2</th>
              <th>TRABAJO FINAL</th><th>FINAL</th><th>R1</th><th>R2</th><th>R3</th><th>PERIODO</th>
            </tr></thead><tbody>
              <tr><td>3</td><td>3001</td><td>Álgebra</td><td>7.0</td><td>7.0</td><td>1.0</td><td>8</td><td></td><td></td><td></td><td>26-1</td></tr>
            </tbody></table>
        )";
        auto g_tf = parsers::parse_calificaciones_html(tf_col_html);
        assert(g_tf.size() == 1);
        assert(g_tf[0].trabajo_final.has_value() && approx(*g_tf[0].trabajo_final, 1.0));
        assert(g_tf[0].final_oficial == "8");

        std::string dash_caps_html = R"(
            <div><h3>MATRÍCULA</h3><h3>12345</h3>
            <h3>CAPACITACIÓN</h3><h3>DISEÑO</h3>
            <h3>SEMESTRE</h3><h3>3</h3></div>
        )";
        auto pc = parsers::parse_dashboard_html(dash_caps_html);
        assert(pc.valid && pc.matricula == "12345" && pc.capacitacion == "DISEÑO" && pc.semestre == "3");

        // Etiqueta <h3> omitida no debe emparejar siguiente etiqueta como valor
        std::string dash_missing_val = R"(
            <div><h3>Capacitación</h3><h3>Semestre</h3><h3>1</h3></div>
        )";
        auto pm = parsers::parse_dashboard_html(dash_missing_val);
        assert(pm.capacitacion.empty() && pm.semestre == "1");

        // Evaluación docente con tarjetas Bootstrap .contact-box
        std::string eval_html = R"(
            <div class="col-lg-4">
              <div class="contact-box center-version">
                <a href="#">
                  <h4 class="m-b-xs"><strong>DOCENTE UNO</strong></h4>
                  <div class="font-bold">Matemáticas</div>
                </a>
                <div class="contact-box-footer">
                  <div class="m-t-xs btn-group">
                    <a href="#" data-modal_url="docente/evaluacion/evaluar">Evaluar</a>
                  </div>
                </div>
              </div>
            </div>
            <div class="col-lg-4">
              <div class="contact-box center-version">
                <a href="#">
                  <h4 class="m-b-xs"><strong>DOCENTE DOS</strong></h4>
                  <div class="font-bold">Historia</div>
                </a>
                <div class="contact-box-footer">Evaluado</div>
              </div>
            </div>
        )";
        auto ev = parsers::parse_evaluacion_html(eval_html);
        assert(ev.mensaje.find("1 docente(s) pendiente(s)") != std::string::npos);
        assert(ev.items_json.find("DOCENTE UNO") != std::string::npos);
        assert(ev.items_json.find("\"pendiente\":true") != std::string::npos);
        assert(ev.items_json.find("\"pendiente\":false") != std::string::npos);

        // Fallback .contact-box en parse_docentes_html
        auto docs_fb = parsers::parse_docentes_html(eval_html);
        assert(docs_fb.size() == 2 && docs_fb[0].docente == "DOCENTE UNO");

        // Fixture real si está presente en el workspace
        std::ifstream real_eval("SIADES/SIADES_evaluacion_docente.html");
        if (real_eval.is_open()) {
            std::ostringstream ss;
            ss << real_eval.rdbuf();
            auto rev = parsers::parse_evaluacion_html(ss.str());
            assert(rev.mensaje.find("10 docente(s) pendiente(s)") != std::string::npos);
            assert(rev.items_json.find("NESTOR GUSTAVO DE LA CRUZ OLAN") != std::string::npos);
        }
    }

    // 3. Pruebas SQLite3 + deduplicación por hash + alcance por matrícula + migración v1->v2
    {
        const std::string tmp_db = "/tmp/cobaem_test_core.db";
        std::remove(tmp_db.c_str());
        db::OfflineDatabase database;
        assert(database.init(tmp_db));
        assert(database.should_sync("000000000001", "calificaciones", 86400));

        // Parseo inválido NO debe bloquear should_sync() por 24h
        assert(!database.ingest_dashboard_html("000000000001", "<html><body>mantenimiento</body></html>"));
        assert(database.should_sync("000000000001", "dashboard", 86400));
        assert(!database.ingest_calificaciones_html("000000000001", "<html><body>error</body></html>"));
        assert(database.should_sync("000000000001", "calificaciones", 86400));

        std::string calif_html = R"(
            <table><thead><tr>
              <th>Semestre</th><th>ID</th><th>Materia</th><th>P1</th><th>P2</th>
              <th>Trabajo F.</th><th>Final</th><th>R1</th><th>R2</th><th>R3</th><th>Periodo</th>
            </tr></thead><tbody>
              <tr><td>1</td><td>1001</td><td>Física</td><td>6.0</td><td>6.4</td><td></td><td></td><td></td><td></td><td></td><td>26-2</td></tr>
            </tbody></table>
        )";
        assert(database.ingest_calificaciones_html("000000000001", calif_html));
        assert(!database.should_sync("000000000001", "calificaciones", 86400));
        // Otra matrícula debe mantener su propio sync_meta independiente
        assert(database.should_sync("000000000002", "calificaciones", 86400));
        auto json = database.get_calificaciones_json("000000000001", 0);
        assert(json.find("\"requiereTf\":true") != std::string::npos);
        assert(json.find("\"trabajoFinal\":null") != std::string::npos);

        // Segunda ingesta con el mismo HTML debe quedar 'unchanged'
        assert(database.ingest_calificaciones_html("000000000001", calif_html));
        assert(database.get_sync_status_json().find("unchanged") != std::string::npos);

        // Protección contra borrado destructivo de pagos ante HTML de error
        std::string pagos_ok = R"(
            <table><thead><tr>
              <th>Fecha Vigencia</th><th>Periodo</th><th>Referencia</th><th>Total</th><th>Concepto</th><th>Materia</th><th>Det</th>
            </tr></thead><tbody>
              <tr><td>2026-09-01</td><td>26-2</td><td>REF1</td><td>$100</td><td>Pago</td><td>-</td><td></td></tr>
            </tbody></table>
        )";
        assert(database.ingest_pagos_html("000000000001", pagos_ok));
        assert(!database.ingest_pagos_html("000000000001", "<html><body><form><input name='al_matricula'><input name='contrasena'></form></body></html>"));
        assert(database.get_pagos_json("000000000001").find("REF1") != std::string::npos);

        assert(database.submit_score("hormiga_run", 42, "{}"));
        assert(database.submit_score("hormiga_run", 10, "{}"));
        assert(database.get_high_score("hormiga_run") == 42);

        // Personalización persistente aislada de alumno_perfil
        std::string dash_v1 = R"(
            <div><h3>Nombre completo</h3><h3>ALUMNO OFICIAL V1</h3>
            <h3>No. Cuenta</h3><h3>000000000001</h3>
            <h3>Semestre</h3><h3>4</h3></div>
        )";
        assert(database.ingest_dashboard_html("000000000001", dash_v1));
        database.update_foto_path("000000000001", "/data/avatars/000000000001.jpg");
        assert(database.set_alumno_personalizacion("000000000001", "Mi Apodo", "/data/custom_avatars/custom.jpg"));

        auto pj1 = database.get_dashboard_json("000000000001");
        assert(pj1.find("\"nombreCompleto\":\"ALUMNO OFICIAL V1\"") != std::string::npos);
        assert(pj1.find("\"customNombre\":\"Mi Apodo\"") != std::string::npos);
        assert(pj1.find("\"nombreMostrado\":\"Mi Apodo\"") != std::string::npos);
        assert(pj1.find("\"fotoEfectivaPath\":\"/data/custom_avatars/custom.jpg\"") != std::string::npos);

        // Al resincronizar el perfil oficial y su foto oficial, NO se sobrescribe la personalización
        std::string dash_v2 = R"(
            <div><h3>Nombre completo</h3><h3>ALUMNO OFICIAL V2</h3>
            <h3>No. Cuenta</h3><h3>000000000001</h3>
            <h3>Semestre</h3><h3>5</h3></div>
        )";
        assert(database.ingest_dashboard_html("000000000001", dash_v2));
        database.update_foto_path("000000000001", "/data/avatars/000000000001_new.jpg");
        auto pj2 = database.get_dashboard_json("000000000001");
        assert(pj2.find("\"nombreCompleto\":\"ALUMNO OFICIAL V2\"") != std::string::npos);
        assert(pj2.find("\"semestre\":\"5\"") != std::string::npos);
        assert(pj2.find("\"customNombre\":\"Mi Apodo\"") != std::string::npos);
        assert(pj2.find("\"nombreMostrado\":\"Mi Apodo\"") != std::string::npos);
        assert(pj2.find("\"fotoLocalPath\":\"/data/avatars/000000000001_new.jpg\"") != std::string::npos);
        assert(pj2.find("\"fotoEfectivaPath\":\"/data/custom_avatars/custom.jpg\"") != std::string::npos);

        // Al limpiar la personalización, regresa al nombre y foto oficial
        database.clear_alumno_personalizacion("000000000001");
        auto pj3 = database.get_dashboard_json("000000000001");
        assert(pj3.find("\"nombreMostrado\":\"ALUMNO OFICIAL V2\"") != std::string::npos);
        assert(pj3.find("\"fotoEfectivaPath\":\"/data/avatars/000000000001_new.jpg\"") != std::string::npos);

        // Base de datos :memory: de Modo Invitado aislada de la BD titular
        db::OfflineDatabase guest_db;
        assert(guest_db.init(":memory:"));
        std::string guest_calif_html = R"(
            <table><thead><tr>
              <th>Semestre</th><th>ID</th><th>Materia</th><th>P1</th><th>P2</th>
              <th>Trabajo F.</th><th>Final</th><th>R1</th><th>R2</th><th>R3</th><th>Periodo</th>
            </tr></thead><tbody>
              <tr><td>3</td><td>9001</td><td>Química Invitada</td><td>9.5</td><td>9.0</td><td></td><td>9</td><td></td><td></td><td></td><td>26-2</td></tr>
            </tbody></table>
        )";
        assert(guest_db.ingest_calificaciones_html("999999999999", guest_calif_html));
        assert(guest_db.get_calificaciones_json("999999999999", 0).find("Química Invitada") != std::string::npos);
        assert(database.get_calificaciones_json("999999999999", 0).find("Química Invitada") == std::string::npos);
        assert(database.get_calificaciones_json("000000000001", 0).find("Física") != std::string::npos);
        guest_db.close();

        database.close();
        std::remove(tmp_db.c_str());

        // Prueba de migración no destructiva v1 -> v2
        const std::string mig_db = "/tmp/cobaem_test_migrate.db";
        std::remove(mig_db.c_str());
        {
            sqlite3* raw = nullptr;
            assert(sqlite3_open(mig_db.c_str(), &raw) == SQLITE_OK);
            const char* v1_sql = R"SQL(
                CREATE TABLE sync_meta (
                    seccion TEXT PRIMARY KEY,
                    last_sync_epoch INTEGER NOT NULL,
                    content_hash TEXT NOT NULL,
                    last_status TEXT
                );
                CREATE TABLE seccion_estado (
                    seccion TEXT NOT NULL,
                    matricula TEXT NOT NULL,
                    titulo TEXT,
                    mensaje TEXT,
                    manual_url TEXT,
                    action_endpoint TEXT,
                    updated_at INTEGER NOT NULL,
                    PRIMARY KEY (seccion, matricula)
                );
                CREATE TABLE alumno_personalizacion (
                    matricula TEXT PRIMARY KEY,
                    custom_nombre TEXT NOT NULL DEFAULT '',
                    custom_foto_path TEXT NOT NULL DEFAULT '',
                    updated_at INTEGER NOT NULL
                );
                CREATE TABLE game_highscores (
                    game_id TEXT PRIMARY KEY,
                    best_score INTEGER NOT NULL DEFAULT 0,
                    extra_json TEXT NOT NULL DEFAULT '{}',
                    updated_at INTEGER NOT NULL
                );
                INSERT INTO sync_meta VALUES('dashboard', 100, 'oldhash', 'updated');
                INSERT INTO alumno_personalizacion VALUES('000000000001', 'Alias Guardado', '/tmp/a.jpg', 100);
                INSERT INTO game_highscores VALUES('hormiga_run', 77, '{}', 100);
                PRAGMA user_version = 1;
            )SQL";
            char* err = nullptr;
            assert(sqlite3_exec(raw, v1_sql, nullptr, nullptr, &err) == SQLITE_OK);
            sqlite3_close(raw);
        }
        db::OfflineDatabase migrated;
        assert(migrated.init(mig_db));
        assert(migrated.get_high_score("hormiga_run") == 77);
        assert(migrated.ingest_dashboard_html("000000000001", "<div><h3>Nombre completo</h3><h3>EST</h3><h3>No. Cuenta</h3><h3>000000000001</h3></div>"));
        assert(migrated.get_dashboard_json("000000000001").find("Alias Guardado") != std::string::npos);
        assert(migrated.should_sync("000000000002", "dashboard", 86400));
        migrated.close();

        {
            sqlite3* raw = nullptr;
            assert(sqlite3_open(mig_db.c_str(), &raw) == SQLITE_OK);
            sqlite3_stmt* st = nullptr;
            assert(sqlite3_prepare_v2(raw, "PRAGMA user_version;", -1, &st, nullptr) == SQLITE_OK);
            assert(sqlite3_step(st) == SQLITE_ROW);
            assert(sqlite3_column_int(st, 0) == 2);
            sqlite3_finalize(st);
            sqlite3_close(raw);
        }
        std::remove(mig_db.c_str());
    }

    // 4. Pruebas de los 3 motores de juegos
    {
        games::HormigaEngine h;
        h.reset_and_start();
        h.jump_press();
        auto s1 = h.step(16.666f);
        assert(s1[0] > 0.0f); // hormiga saltó
        assert(s1[4] == 1.0f); // playing
        h.jump_release();

        auto d = games::apply_dilema_choice(95, 50, 50, 10, -60, 0);
        assert(d[0] == 100 && d[1] == 0 && d[2] == 50);
        assert(games::evaluate_dilema_style(80, 30, 40) == "Protector");
        assert(games::evaluate_dilema_style(50, 52, 48) == "Equilibrado");

        bool saw_math = false, saw_mayor = false, saw_stroop = false;
        for (uint32_t seed = 1; seed < 40; ++seed) {
            std::string j = games::generate_reflejo_challenge_json(seed, 3);
            if (j.find("\"tipo\":\"math\"") != std::string::npos) saw_math = true;
            if (j.find("\"tipo\":\"mayor\"") != std::string::npos) saw_mayor = true;
            if (j.find("\"tipo\":\"stroop\"") != std::string::npos) saw_stroop = true;
        }
        assert(saw_math && saw_mayor && saw_stroop);
    }

    std::cout << "ALL C++17 CORE TESTS PASSED!" << std::endl;
    return 0;
}
