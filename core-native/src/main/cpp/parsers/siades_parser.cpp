#include "parsers/siades_parser.hpp"

#include <algorithm>
#include <cctype>
#include <cstdio>
#include <iomanip>
#include <regex>
#include <sstream>
#include <unordered_map>

namespace cobaem::parsers {

namespace {

std::string collapse_ws(const std::string& s) {
    std::string out;
    out.reserve(s.size());
    bool in_ws = false;
    for (unsigned char c : s) {
        if (std::isspace(c)) {
            if (!in_ws) {
                out.push_back(' ');
                in_ws = true;
            }
        } else {
            out.push_back(static_cast<char>(c));
            in_ws = false;
        }
    }
    return trim(out);
}

void replace_all(std::string& s, const std::string& from, const std::string& to) {
    if (from.empty()) return;
    size_t pos = 0;
    while ((pos = s.find(from, pos)) != std::string::npos) {
        s.replace(pos, from.size(), to);
        pos += to.size();
    }
}

void append_utf8(std::string& out, uint32_t cp) {
    if (cp <= 0x7F) {
        out.push_back(static_cast<char>(cp));
    } else if (cp <= 0x7FF) {
        out.push_back(static_cast<char>(0xC0 | (cp >> 6)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else if (cp <= 0xFFFF) {
        out.push_back(static_cast<char>(0xE0 | (cp >> 12)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else if (cp <= 0x10FFFF) {
        out.push_back(static_cast<char>(0xF0 | (cp >> 18)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 12) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    }
}

std::string normalize_header(const std::string& h) {
    std::string s = trim(h);
    // Normalizar mayúsculas y minúsculas acentuadas UTF-8 antes de bajar ASCII
    replace_all(s, "Á", "a");
    replace_all(s, "É", "e");
    replace_all(s, "Í", "i");
    replace_all(s, "Ó", "o");
    replace_all(s, "Ú", "u");
    replace_all(s, "Ñ", "n");
    replace_all(s, "Ü", "u");
    replace_all(s, "á", "a");
    replace_all(s, "é", "e");
    replace_all(s, "í", "i");
    replace_all(s, "ó", "o");
    replace_all(s, "ú", "u");
    replace_all(s, "ñ", "n");
    replace_all(s, "ü", "u");
    s = to_lower_ascii(s);
    replace_all(s, ".", "");
    return s;
}

bool is_dashboard_label(const std::string& norm) {
    return norm.find("nombre completo") != std::string::npos
        || norm.find("no cuenta") != std::string::npos
        || norm == "matricula"
        || norm == "estado"
        || norm == "inscrito"
        || norm.find("capacitacion") != std::string::npos
        || norm == "semestre"
        || norm.find("grupo actual") != std::string::npos
        || norm == "grupo"
        || norm == "plantel"
        || norm.find("descargar qr") != std::string::npos;
}

std::string strip_comments_scripts_styles(const std::string& html) {
    std::string out = html;
    // Eliminar comentarios HTML <!-- ... -->
    {
        std::string cleaned;
        cleaned.reserve(out.size());
        size_t pos = 0;
        while (pos < out.size()) {
            size_t s = out.find("<!--", pos);
            if (s == std::string::npos) {
                cleaned.append(out, pos, out.size() - pos);
                break;
            }
            cleaned.append(out, pos, s - pos);
            size_t e = out.find("-->", s + 4);
            if (e == std::string::npos) break;
            pos = e + 3;
        }
        out.swap(cleaned);
    }
    for (const char* tag : {"script", "style"}) {
        std::string lower = to_lower_ascii(out);
        std::string open_t = std::string("<") + tag;
        std::string close_t = std::string("</") + tag + ">";
        std::string cleaned;
        cleaned.reserve(out.size());
        size_t pos = 0;
        while (pos < out.size()) {
            size_t s = lower.find(open_t, pos);
            if (s == std::string::npos) {
                cleaned.append(out, pos, out.size() - pos);
                break;
            }
            size_t after = s + open_t.size();
            if (after < lower.size()) {
                char ch = lower[after];
                if (ch != '>' && !std::isspace(static_cast<unsigned char>(ch)) && ch != '/') {
                    cleaned.append(out, pos, after - pos);
                    pos = after;
                    continue;
                }
            }
            cleaned.append(out, pos, s - pos);
            size_t e = lower.find(close_t, after);
            if (e == std::string::npos) break;
            pos = e + close_t.size();
        }
        out.swap(cleaned);
    }
    return out;
}

size_t find_tag_end(const std::string& html, size_t start) {
    char in_quote = 0;
    for (size_t i = start; i < html.size(); ++i) {
        char c = html[i];
        if (in_quote != 0) {
            if (c == in_quote) in_quote = 0;
        } else {
            if (c == '"' || c == '\'') {
                in_quote = c;
            } else if (c == '>') {
                return i;
            }
        }
    }
    return std::string::npos;
}

std::string extract_attr_value(const std::string& attrs, const std::string& attr_name) {
    std::string lower_attrs = to_lower_ascii(attrs);
    std::string target = to_lower_ascii(attr_name);
    size_t pos = 0;
    while (pos < lower_attrs.size()) {
        size_t idx = lower_attrs.find(target, pos);
        if (idx == std::string::npos) return "";
        if (idx > 0 && (std::isalnum(static_cast<unsigned char>(lower_attrs[idx - 1])) || lower_attrs[idx - 1] == '-' || lower_attrs[idx - 1] == '_')) {
            pos = idx + target.size();
            continue;
        }
        size_t after = idx + target.size();
        while (after < lower_attrs.size() && std::isspace(static_cast<unsigned char>(lower_attrs[after]))) after++;
        if (after >= lower_attrs.size() || lower_attrs[after] != '=') {
            pos = after;
            continue;
        }
        after++;
        while (after < attrs.size() && std::isspace(static_cast<unsigned char>(attrs[after]))) after++;
        if (after >= attrs.size()) return "";
        if (attrs[after] == '"' || attrs[after] == '\'') {
            char q = attrs[after++];
            size_t end = attrs.find(q, after);
            if (end == std::string::npos) return attrs.substr(after);
            return decode_html_entities(trim(attrs.substr(after, end - after)));
        } else {
            size_t end = after;
            while (end < attrs.size() && !std::isspace(static_cast<unsigned char>(attrs[end])) && attrs[end] != '>') end++;
            return decode_html_entities(trim(attrs.substr(after, end - after)));
        }
    }
    return "";
}

bool has_class_token(const std::string& attrs, const std::string& token) {
    std::string cls = " " + to_lower_ascii(extract_attr_value(attrs, "class")) + " ";
    std::string needle = " " + to_lower_ascii(token) + " ";
    for (char& c : cls) {
        if (std::isspace(static_cast<unsigned char>(c))) c = ' ';
    }
    return cls.find(needle) != std::string::npos;
}

std::optional<double> parse_opt_double(const std::string& raw) {
    std::string s = trim(raw);
    if (s.empty() || s == "-" || s == "—" || s == "N/A" || s == "n/a") {
        return std::nullopt;
    }
    replace_all(s, ",", ".");
    try {
        size_t idx = 0;
        double val = std::stod(s, &idx);
        if (idx == 0) return std::nullopt;
        return val;
    } catch (...) {
        return std::nullopt;
    }
}

int parse_int_safe(const std::string& raw, int fallback = 0) {
    std::string s = trim(raw);
    if (s.empty()) return fallback;
    try {
        return std::stoi(s);
    } catch (...) {
        return fallback;
    }
}

struct Cell {
    std::string text;
    std::string href;
};

struct HtmlTable {
    std::vector<std::string> headers;
    std::vector<std::vector<Cell>> rows;
};

// Extrae todos los elementos coincidentes con una etiqueta simple (sin anidamiento del mismo tag).
std::vector<std::pair<std::string, std::string>> extract_elements(
    const std::string& html,
    const std::string& tag
) {
    std::vector<std::pair<std::string, std::string>> out;
    std::string cleaned = strip_comments_scripts_styles(html);
    std::string lower = to_lower_ascii(cleaned);
    std::string open_pat = "<" + tag;
    std::string close_pat = "</" + tag + ">";

    size_t pos = 0;
    while (pos < lower.size()) {
        size_t start = lower.find(open_pat, pos);
        if (start == std::string::npos) break;
        size_t after_name = start + open_pat.size();
        if (after_name < lower.size()) {
            char next = lower[after_name];
            if (next != '>' && !std::isspace(static_cast<unsigned char>(next)) && next != '/') {
                pos = after_name;
                continue;
            }
        }
        size_t open_end = find_tag_end(cleaned, after_name);
        if (open_end == std::string::npos) break;
        std::string attrs = cleaned.substr(after_name, open_end - after_name);
        if (!attrs.empty() && attrs.back() == '/') {
            out.emplace_back(attrs, "");
            pos = open_end + 1;
            continue;
        }
        size_t close_start = lower.find(close_pat, open_end + 1);
        if (close_start == std::string::npos) break;
        std::string inner = cleaned.substr(open_end + 1, close_start - (open_end + 1));
        out.emplace_back(attrs, inner);
        pos = close_start + close_pat.size();
    }
    return out;
}

// Extrae el contenido completo de cada <div class="...contact-box..."> respetando divs anidados.
std::vector<std::string> extract_contact_box_blocks(const std::string& html) {
    std::vector<std::string> blocks;
    std::string cleaned = strip_comments_scripts_styles(html);
    std::string lower = to_lower_ascii(cleaned);

    size_t pos = 0;
    while (pos < lower.size()) {
        size_t start = lower.find("<div", pos);
        if (start == std::string::npos) break;
        size_t after_name = start + 4;
        if (after_name < lower.size()) {
            char next = lower[after_name];
            if (next != '>' && !std::isspace(static_cast<unsigned char>(next)) && next != '/') {
                pos = after_name;
                continue;
            }
        }
        size_t open_end = find_tag_end(cleaned, after_name);
        if (open_end == std::string::npos) break;
        std::string attrs = cleaned.substr(after_name, open_end - after_name);
        if (!has_class_token(attrs, "contact-box") || has_class_token(attrs, "contact-box-footer")) {
            pos = open_end + 1;
            continue;
        }

        // Contar profundidad de <div> / </div> para cerrar la tarjeta exacta
        int depth = 1;
        size_t scan = open_end + 1;
        size_t block_end = cleaned.size();
        while (scan < lower.size() && depth > 0) {
            size_t next_open = lower.find("<div", scan);
            size_t next_close = lower.find("</div", scan);
            if (next_close == std::string::npos) {
                block_end = cleaned.size();
                break;
            }
            if (next_open != std::string::npos && next_open < next_close) {
                size_t na = next_open + 4;
                if (na < lower.size() && (lower[na] == '>' || std::isspace(static_cast<unsigned char>(lower[na])) || lower[na] == '/')) {
                    size_t ne = find_tag_end(cleaned, na);
                    if (ne == std::string::npos) break;
                    std::string nattrs = cleaned.substr(na, ne - na);
                    if (nattrs.empty() || nattrs.back() != '/') {
                        depth++;
                    }
                    scan = ne + 1;
                } else {
                    scan = na;
                }
            } else {
                size_t ce = find_tag_end(cleaned, next_close + 5);
                if (ce == std::string::npos) break;
                depth--;
                if (depth == 0) {
                    block_end = next_close;
                }
                scan = ce + 1;
            }
        }
        blocks.push_back(cleaned.substr(open_end + 1, block_end - (open_end + 1)));
        pos = scan;
    }
    return blocks;
}

struct ContactBoxInfo {
    std::string docente;
    std::string materia;
    bool pendiente = false;
};

ContactBoxInfo parse_single_contact_box(const std::string& block) {
    ContactBoxInfo info;
    auto h4s = extract_elements(block, "h4");
    if (!h4s.empty()) {
        info.docente = collapse_ws(decode_html_entities(strip_html_tags(h4s[0].second)));
    }
    if (info.docente.empty()) {
        auto h3s = extract_elements(block, "h3");
        if (!h3s.empty()) {
            info.docente = collapse_ws(decode_html_entities(strip_html_tags(h3s[0].second)));
        }
    }

    auto divs = extract_elements(block, "div");
    for (const auto& [dattrs, dinner] : divs) {
        if (has_class_token(dattrs, "font-bold")) {
            info.materia = collapse_ws(decode_html_entities(strip_html_tags(dinner)));
            if (!info.materia.empty()) break;
        }
    }

    std::string lower_block = to_lower_ascii(block);
    if (lower_block.find("docente/evaluacion/evaluar") != std::string::npos) {
        info.pendiente = true;
    } else {
        auto links = extract_elements(block, "a");
        for (const auto& [lattrs, linner] : links) {
            (void)lattrs;
            std::string txt = to_lower_ascii(collapse_ws(decode_html_entities(strip_html_tags(linner))));
            if (txt == "evaluar") {
                info.pendiente = true;
                break;
            }
        }
    }
    return info;
}

std::string extract_first_href_at(const std::string& html, const std::string& lower, size_t search_from) {
    size_t pos = lower.find("href=", search_from);
    if (pos == std::string::npos) return "";
    pos += 5;
    while (pos < html.size() && std::isspace(static_cast<unsigned char>(html[pos]))) pos++;
    if (pos >= html.size()) return "";
    char quote = html[pos];
    if (quote == '"' || quote == '\'') {
        pos++;
        size_t end = html.find(quote, pos);
        if (end == std::string::npos) return "";
        return decode_html_entities(trim(html.substr(pos, end - pos)));
    } else {
        size_t end = pos;
        while (end < html.size() && !std::isspace(static_cast<unsigned char>(html[end])) && html[end] != '>') {
            end++;
        }
        return decode_html_entities(trim(html.substr(pos, end - pos)));
    }
}

std::string extract_first_href(const std::string& html) {
    std::string lower = to_lower_ascii(html);
    return extract_first_href_at(html, lower, 0);
}

std::vector<HtmlTable> extract_tables(const std::string& html) {
    std::vector<HtmlTable> tables;
    auto raw_tables = extract_elements(html, "table");
    for (const auto& [tattrs, tinner] : raw_tables) {
        (void)tattrs;
        HtmlTable table;
        auto theads = extract_elements(tinner, "thead");
        if (!theads.empty()) {
            auto ths = extract_elements(theads[0].second, "th");
            for (const auto& [hattrs, hinner] : ths) {
                (void)hattrs;
                table.headers.push_back(collapse_ws(decode_html_entities(strip_html_tags(hinner))));
            }
        }
        std::string body_html = tinner;
        auto tbodies = extract_elements(tinner, "tbody");
        if (!tbodies.empty()) {
            body_html = tbodies[0].second;
        }
        auto trs = extract_elements(body_html, "tr");
        for (const auto& [rattrs, rinner] : trs) {
            (void)rattrs;
            // Si no había thead, intentar obtener headers de la primera fila con th
            if (table.headers.empty()) {
                auto ths = extract_elements(rinner, "th");
                if (!ths.empty()) {
                    for (const auto& [ha, hi] : ths) {
                        (void)ha;
                        table.headers.push_back(collapse_ws(decode_html_entities(strip_html_tags(hi))));
                    }
                    continue;
                }
            }
            auto tds = extract_elements(rinner, "td");
            if (tds.empty()) continue;
            std::vector<Cell> row;
            row.reserve(tds.size());
            for (const auto& [dattrs, dinner] : tds) {
                (void)dattrs;
                Cell c;
                c.text = collapse_ws(decode_html_entities(strip_html_tags(dinner)));
                c.href = extract_first_href(dinner);
                row.push_back(std::move(c));
            }
            table.rows.push_back(std::move(row));
        }
        if (!table.headers.empty() || !table.rows.empty()) {
            tables.push_back(std::move(table));
        }
    }
    return tables;
}

int find_col(const std::vector<std::string>& headers, const std::vector<std::string>& candidates, int fallback) {
    // Pasada 1: coincidencia exacta para evitar colisiones como "final" vs "trabajo final"
    for (size_t i = 0; i < headers.size(); ++i) {
        std::string nh = normalize_header(headers[i]);
        for (const auto& cand : candidates) {
            if (nh == cand) {
                return static_cast<int>(i);
            }
        }
    }
    // Pasada 2: coincidencia por subcadena
    for (size_t i = 0; i < headers.size(); ++i) {
        std::string nh = normalize_header(headers[i]);
        for (const auto& cand : candidates) {
            if (nh.find(cand) != std::string::npos) {
                return static_cast<int>(i);
            }
        }
    }
    return fallback;
}

std::string cell_text(const std::vector<Cell>& row, int idx) {
    if (idx < 0 || static_cast<size_t>(idx) >= row.size()) return "";
    return row[static_cast<size_t>(idx)].text;
}

std::string cell_href(const std::vector<Cell>& row, int idx) {
    if (idx < 0 || static_cast<size_t>(idx) >= row.size()) return "";
    return row[static_cast<size_t>(idx)].href;
}

std::string extract_first_pdf_url(const std::string& html) {
    std::string lower = to_lower_ascii(html);
    size_t pos = 0;
    while ((pos = lower.find("href=", pos)) != std::string::npos) {
        std::string href = extract_first_href_at(html, lower, pos);
        std::string lh = to_lower_ascii(href);
        if (lh.find(".pdf") != std::string::npos) {
            return href;
        }
        pos += 5;
    }
    return "";
}

std::string strip_scripts_and_styles(const std::string& html) {
    return strip_comments_scripts_styles(html);
}

} // namespace

std::string fnv1a64_hex(const std::string& input) {
    uint64_t hash = 14695981039346656037ULL;
    for (unsigned char c : input) {
        hash ^= static_cast<uint64_t>(c);
        hash *= 1099511628211ULL;
    }
    std::ostringstream oss;
    oss << std::hex << std::setfill('0') << std::setw(16) << hash;
    return oss.str();
}

std::string json_escape(const std::string& s) {
    std::string out;
    out.reserve(s.size() + 8);
    for (unsigned char c : s) {
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c < 0x20) {
                    char buf[8];
                    std::snprintf(buf, sizeof(buf), "\\u%04x", c);
                    out += buf;
                } else {
                    out.push_back(static_cast<char>(c));
                }
        }
    }
    return out;
}

std::string trim(const std::string& s) {
    size_t start = 0;
    while (start < s.size() && std::isspace(static_cast<unsigned char>(s[start]))) start++;
    size_t end = s.size();
    while (end > start && std::isspace(static_cast<unsigned char>(s[end - 1]))) end--;
    return s.substr(start, end - start);
}

std::string to_lower_ascii(const std::string& s) {
    std::string out = s;
    for (char& c : out) {
        if (c >= 'A' && c <= 'Z') c = static_cast<char>(c - 'A' + 'a');
    }
    return out;
}

std::string strip_html_tags(const std::string& html) {
    std::string no_scripts = strip_scripts_and_styles(html);
    std::string out;
    out.reserve(no_scripts.size());
    bool in_tag = false;
    for (char c : no_scripts) {
        if (c == '<') {
            in_tag = true;
            out.push_back(' ');
        } else if (c == '>') {
            in_tag = false;
        } else if (!in_tag) {
            out.push_back(c);
        }
    }
    return out;
}

std::string decode_html_entities(const std::string& text) {
    static const std::unordered_map<std::string, std::string> named = {
        {"&nbsp;", " "}, {"&amp;", "&"}, {"&lt;", "<"}, {"&gt;", ">"},
        {"&quot;", "\""}, {"&apos;", "'"}, {"&#39;", "'"},
        {"&aacute;", "á"}, {"&eacute;", "é"}, {"&iacute;", "í"}, {"&oacute;", "ó"}, {"&uacute;", "ú"},
        {"&Aacute;", "Á"}, {"&Eacute;", "É"}, {"&Iacute;", "Í"}, {"&Oacute;", "Ó"}, {"&Uacute;", "Ú"},
        {"&ntilde;", "ñ"}, {"&Ntilde;", "Ñ"}, {"&uuml;", "ü"}, {"&Uuml;", "Ü"},
        {"&iquest;", "¿"}, {"&iexcl;", "¡"}, {"&deg;", "°"}, {"&ndash;", "-"}, {"&mdash;", "—"}
    };

    std::string out;
    out.reserve(text.size());
    size_t i = 0;
    while (i < text.size()) {
        if (text[i] == '&') {
            size_t semi = text.find(';', i + 1);
            if (semi != std::string::npos && semi - i <= 10) {
                std::string ent = text.substr(i, semi - i + 1);
                auto it = named.find(ent);
                if (it != named.end()) {
                    out += it->second;
                    i = semi + 1;
                    continue;
                }
                if (ent.size() > 3 && ent[1] == '#') {
                    try {
                        uint32_t cp = (ent[2] == 'x' || ent[2] == 'X')
                            ? static_cast<uint32_t>(std::stoul(ent.substr(3, ent.size() - 4), nullptr, 16))
                            : static_cast<uint32_t>(std::stoul(ent.substr(2, ent.size() - 3), nullptr, 10));
                        append_utf8(out, cp);
                        i = semi + 1;
                        continue;
                    } catch (...) {}
                }
            }
        }
        out.push_back(text[i]);
        i++;
    }
    return out;
}

DashboardProfile parse_dashboard_html(const std::string& html) {
    DashboardProfile profile;
    // Extrae pares consecutivos <h3>Etiqueta</h3><h3>Valor</h3>
    auto headings = extract_elements(html, "h3");
    for (size_t i = 0; i + 1 < headings.size(); ++i) {
        std::string label = normalize_header(collapse_ws(decode_html_entities(strip_html_tags(headings[i].second))));
        std::string value = collapse_ws(decode_html_entities(strip_html_tags(headings[i + 1].second)));
        std::string value_norm = normalize_header(value);
        if (value.empty() || is_dashboard_label(value_norm)) continue;

        if (label.find("nombre completo") != std::string::npos) {
            profile.nombre_completo = value;
            i++;
        } else if (label.find("no cuenta") != std::string::npos || label == "matricula") {
            profile.matricula = value;
            i++;
        } else if (label == "estado") {
            profile.estado = value;
            i++;
        } else if (label == "inscrito") {
            profile.inscrito = value;
            i++;
        } else if (label.find("capacitacion") != std::string::npos) {
            profile.capacitacion = value;
            i++;
        } else if (label == "semestre") {
            profile.semestre = value;
            i++;
        } else if (label.find("grupo actual") != std::string::npos || label == "grupo") {
            profile.grupo_actual = value;
            i++;
        } else if (label == "plantel") {
            profile.plantel = value;
            i++;
        }
    }

    profile.valid = !profile.matricula.empty() || !profile.nombre_completo.empty() || !profile.semestre.empty();
    return profile;
}

std::vector<cobaem::domain::GradeRecord> parse_calificaciones_html(const std::string& html) {
    std::vector<cobaem::domain::GradeRecord> out;
    auto tables = extract_tables(html);
    if (tables.empty()) return out;

    // Buscar la tabla que contenga P1/P2/Materia
    const HtmlTable* target = &tables[0];
    for (const auto& t : tables) {
        if (find_col(t.headers, {"materia"}, -1) >= 0 && find_col(t.headers, {"p1"}, -1) >= 0) {
            target = &t;
            break;
        }
    }

    int c_sem = find_col(target->headers, {"semestre", "sem"}, 0);
    int c_id = find_col(target->headers, {"id"}, 1);
    int c_mat = find_col(target->headers, {"materia", "asignatura"}, 2);
    int c_p1 = find_col(target->headers, {"p1"}, 3);
    int c_p2 = find_col(target->headers, {"p2"}, 4);
    int c_tf = find_col(target->headers, {"trabajo f", "trabajo final", "tf"}, 5);
    int c_fin = find_col(target->headers, {"final"}, 6);
    int c_r1 = find_col(target->headers, {"r1"}, 7);
    int c_r2 = find_col(target->headers, {"r2"}, 8);
    int c_r3 = find_col(target->headers, {"r3"}, 9);
    int c_per = find_col(target->headers, {"periodo"}, 10);

    for (const auto& row : target->rows) {
        if (row.size() < 5) continue;
        cobaem::domain::GradeRecord g;
        g.semestre = parse_int_safe(cell_text(row, c_sem), 0);
        g.materia_id = cell_text(row, c_id);
        g.materia = cell_text(row, c_mat);
        if (g.materia.empty()) continue;
        g.p1 = parse_opt_double(cell_text(row, c_p1));
        g.p2 = parse_opt_double(cell_text(row, c_p2));
        // Trabajo Final queda nullopt (vacío) si no hay valor numérico en la tabla.
        g.trabajo_final = parse_opt_double(cell_text(row, c_tf));
        g.final_oficial = cell_text(row, c_fin);
        g.r1 = cell_text(row, c_r1);
        g.r2 = cell_text(row, c_r2);
        g.r3 = cell_text(row, c_r3);
        g.periodo = cell_text(row, c_per);
        out.push_back(std::move(g));
    }
    return out;
}

std::vector<MateriaRecord> parse_materias_html(const std::string& html) {
    std::vector<MateriaRecord> out;
    auto tables = extract_tables(html);
    if (tables.empty()) return out;
    const auto& t = tables[0];

    int c_num = find_col(t.headers, {"#"}, 0);
    int c_nom = find_col(t.headers, {"nombre", "materia"}, 1);
    int c_sem = find_col(t.headers, {"sem", "semestre"}, 2);
    int c_cla = find_col(t.headers, {"clave"}, 3);
    int c_id = find_col(t.headers, {"id"}, 4);
    int c_tip = find_col(t.headers, {"tipo"}, 5);

    int seq = 1;
    for (const auto& row : t.rows) {
        if (row.size() < 2) continue;
        MateriaRecord m;
        m.numero = parse_int_safe(cell_text(row, c_num), seq);
        m.nombre = cell_text(row, c_nom);
        m.semestre = parse_int_safe(cell_text(row, c_sem), 0);
        m.clave = cell_text(row, c_cla);
        m.materia_id = cell_text(row, c_id);
        if (m.materia_id.empty()) m.materia_id = m.clave.empty() ? std::to_string(seq) : m.clave;
        m.tipo = cell_text(row, c_tip);
        if (!m.nombre.empty()) {
            out.push_back(std::move(m));
            seq++;
        }
    }
    return out;
}

std::vector<PagoRecord> parse_pagos_html(const std::string& html) {
    std::vector<PagoRecord> out;
    auto tables = extract_tables(html);
    if (tables.empty()) return out;
    const auto& t = tables[0];

    int c_fec = find_col(t.headers, {"fecha vigencia", "fecha"}, 0);
    int c_per = find_col(t.headers, {"periodo"}, 1);
    int c_ref = find_col(t.headers, {"referencia"}, 2);
    int c_tot = find_col(t.headers, {"total", "monto", "importe"}, 3);
    int c_con = find_col(t.headers, {"concepto"}, 4);
    int c_mat = find_col(t.headers, {"materia"}, 5);
    int c_det = find_col(t.headers, {"det", "detalle"}, 6);

    int idx = 0;
    for (const auto& row : t.rows) {
        if (row.empty()) continue;
        PagoRecord p;
        p.row_index = idx++;
        p.fecha_vigencia = cell_text(row, c_fec);
        p.periodo = cell_text(row, c_per);
        p.referencia = cell_text(row, c_ref);
        p.total = cell_text(row, c_tot);
        p.concepto = cell_text(row, c_con);
        p.materia = cell_text(row, c_mat);
        p.detalle = cell_text(row, c_det);
        p.detalle_link = cell_href(row, c_det);
        if (p.detalle_link.empty()) {
            for (const auto& c : row) {
                if (!c.href.empty()) {
                    p.detalle_link = c.href;
                    break;
                }
            }
        }
        out.push_back(std::move(p));
    }
    return out;
}

std::vector<DocenteRecord> parse_docentes_html(const std::string& html) {
    std::vector<DocenteRecord> out;
    auto tables = extract_tables(html);
    if (!tables.empty() && !tables[0].rows.empty()) {
        const auto& t = tables[0];

        int c_num = find_col(t.headers, {"#"}, 0);
        int c_doc = find_col(t.headers, {"docente", "profesor"}, 1);
        int c_mat = find_col(t.headers, {"materia", "asignatura"}, 2);
        int c_sem = find_col(t.headers, {"semestre", "sem"}, 3);

        int seq = 1;
        for (const auto& row : t.rows) {
            if (row.size() < 2) continue;
            DocenteRecord d;
            d.numero = parse_int_safe(cell_text(row, c_num), seq);
            d.docente = cell_text(row, c_doc);
            d.materia = cell_text(row, c_mat);
            d.semestre = cell_text(row, c_sem);
            if (!d.docente.empty() || !d.materia.empty()) {
                out.push_back(std::move(d));
                seq++;
            }
        }
        return out;
    }

    // Fallback: tarjetas Bootstrap .contact-box (mismo patrón usado en Evaluación Docente)
    auto boxes = extract_contact_box_blocks(html);
    int seq = 1;
    for (const auto& block : boxes) {
        auto info = parse_single_contact_box(block);
        if (!info.docente.empty() || !info.materia.empty()) {
            DocenteRecord d;
            d.numero = seq++;
            d.docente = std::move(info.docente);
            d.materia = std::move(info.materia);
            d.semestre = "";
            out.push_back(std::move(d));
        }
    }
    return out;
}

SeccionEstadoRecord parse_evaluacion_html(const std::string& html) {
    SeccionEstadoRecord rec;
    rec.seccion = "evaluacion_docente";
    rec.titulo = "Evaluación Docente";
    rec.action_endpoint = "https://saesc.cobaemex.edu.mx/siades/docente/evaluacion";

    auto boxes = extract_contact_box_blocks(html);
    if (!boxes.empty()) {
        std::ostringstream items_oss;
        items_oss << "[";
        int total_cards = 0;
        int pending_count = 0;
        for (const auto& block : boxes) {
            auto info = parse_single_contact_box(block);
            if (info.docente.empty() && info.materia.empty()) continue;
            if (total_cards > 0) items_oss << ",";
            items_oss << "{\"docente\":\"" << json_escape(info.docente) << "\","
                      << "\"materia\":\"" << json_escape(info.materia) << "\","
                      << "\"pendiente\":" << (info.pendiente ? "true" : "false") << "}";
            total_cards++;
            if (info.pendiente) pending_count++;
        }
        items_oss << "]";
        if (total_cards > 0) {
            rec.items_json = items_oss.str();
            if (pending_count > 0) {
                rec.mensaje = "Tienes " + std::to_string(pending_count) +
                    " docente(s) pendiente(s) por evaluar en SIADES.";
            } else {
                rec.mensaje = "Evaluación docente completada (" +
                    std::to_string(total_cards) + " docentes evaluados).";
            }
            return rec;
        }
    }

    std::string lower = to_lower_ascii(html);
    auto tables = extract_tables(html);
    if (!tables.empty() && !tables[0].rows.empty()) {
        rec.mensaje = "Tienes docentes pendientes por evaluar en el portal SIADES (" +
            std::to_string(tables[0].rows.size()) + " registros).";
    } else if (lower.find("ya realiz") != std::string::npos || lower.find("completad") != std::string::npos) {
        rec.mensaje = "Evaluación docente completada o sin encuestas pendientes.";
    } else if (lower.find("no hay") != std::string::npos || lower.find("no se encontr") != std::string::npos) {
        rec.mensaje = "No hay evaluaciones docentes activas en este momento.";
    } else {
        rec.mensaje = "Sin evaluaciones pendientes detectadas. Puedes verificar directamente en SIADES.";
    }
    return rec;
}

SeccionEstadoRecord parse_solicitud_html(const std::string& html, const std::string& tipo) {
    SeccionEstadoRecord rec;
    rec.seccion = "solicitud_" + tipo;
    if (tipo == "constancia") {
        rec.titulo = "Solicitud de Constancia de Estudios";
        rec.action_endpoint = "/siades/alumno/solicitud/solicitud_cons";
    } else {
        rec.titulo = "Solicitud de Credencial Escolar";
        rec.action_endpoint = "/siades/alumno/solicitud/solicitud_cred";
    }
    rec.manual_url = extract_first_pdf_url(html);

    std::string lower = to_lower_ascii(html);
    auto tables = extract_tables(html);
    if (!tables.empty() && !tables[0].rows.empty()) {
        rec.mensaje = "Se encontraron " + std::to_string(tables[0].rows.size()) + " solicitudes registradas.";
    } else if (lower.find("nueva solicitud") != std::string::npos) {
        rec.mensaje = "Listo para iniciar una nueva solicitud de " + tipo + " en SIADES.";
    } else {
        rec.mensaje = "Consulta el estado o inicia tu solicitud de " + tipo + ".";
    }
    return rec;
}

} // namespace cobaem::parsers
