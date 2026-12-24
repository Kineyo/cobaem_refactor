#include "games/game_engines.hpp"

#include "parsers/siades_parser.hpp"

#include <algorithm>
#include <sstream>

namespace cobaem::games {

namespace {

uint32_t xorshift32(uint32_t state) {
    if (state == 0) state = 1337u;
    state ^= state << 13;
    state ^= state >> 17;
    state ^= state << 5;
    return state;
}

int clamp_int(int v, int lo, int hi) {
    return std::max(lo, std::min(hi, v));
}

} // namespace

HormigaEngine::HormigaEngine() {
    reset_and_start();
    playing_ = false;
}

float HormigaEngine::next_unit_float() {
    rng_state_ = xorshift32(rng_state_);
    return static_cast<float>(rng_state_ & 0x00FFFFFFu) / static_cast<float>(0x01000000u);
}

void HormigaEngine::reset_and_start() {
    playing_ = true;
    game_over_ = false;
    score_ = 0;
    score_accum_ms_ = 0.0f;
    speed_ = 6.0f;
    obstacle_x_ = 750.0f + next_unit_float() * 350.0f;
    ant_height_ = 0.0f;
    ant_velocity_ = 0.0f;
}

void HormigaEngine::jump_press() {
    if (!game_over_ && playing_ && ant_height_ <= 0.001f) {
        ant_velocity_ = 15.0f;
    }
}

void HormigaEngine::jump_release() {
    if (playing_ && ant_velocity_ > 6.0f) {
        ant_velocity_ = 6.0f;
    }
}

std::array<float, 6> HormigaEngine::step(float dt_ms) {
    if (!playing_) {
        return {ant_height_, obstacle_x_, speed_, static_cast<float>(score_), 0.0f, game_over_ ? 1.0f : 0.0f};
    }

    // Clamp dt para evitar saltos bruscos si la app se pausa.
    float clamped_dt = std::max(0.0f, std::min(dt_ms, 50.0f));
    float frame_ratio = clamped_dt / 16.666f;

    // Puntaje y aceleración progresiva idéntica al original (1 punto cada 100ms, +0.7 cada 100 pts)
    score_accum_ms_ += clamped_dt;
    while (score_accum_ms_ >= 100.0f) {
        score_accum_ms_ -= 100.0f;
        score_ += 1;
        if (score_ % 100 == 0) {
            speed_ += 0.7f;
        }
    }

    // Física vertical de la hormiga
    ant_velocity_ -= 0.8f * frame_ratio;
    ant_height_ += ant_velocity_ * frame_ratio;
    if (ant_height_ <= 0.0f) {
        ant_height_ = 0.0f;
        ant_velocity_ = 0.0f;
    }

    // Movimiento y respawn del obstáculo
    obstacle_x_ -= speed_ * frame_ratio;
    if (obstacle_x_ < -80.0f) {
        obstacle_x_ = 750.0f + next_unit_float() * 350.0f;
    }

    // Hitbox AABB exacta de HormigaRunKt.smali
    constexpr float ant_left = 32.0f;
    constexpr float ant_right = ant_left + 78.0f;
    float ant_bottom = ant_height_ + 51.0f;
    float ant_top = ant_bottom + 40.0f;

    float obs_left = obstacle_x_;
    float obs_right = obs_left + 35.0f;
    constexpr float obs_bottom = 51.0f;
    constexpr float obs_top = obs_bottom + 55.0f;

    constexpr float pad_x = 30.0f;
    constexpr float pad_y = 25.0f;

    bool collides = (ant_right - pad_x > obs_left) &&
                    (ant_left + pad_x < obs_right) &&
                    (ant_bottom + pad_y < obs_top) &&
                    (ant_top - pad_y > obs_bottom);

    if (collides) {
        playing_ = false;
        game_over_ = true;
    }

    return {
        ant_height_,
        obstacle_x_,
        speed_,
        static_cast<float>(score_),
        playing_ ? 1.0f : 0.0f,
        game_over_ ? 1.0f : 0.0f
    };
}

std::string evaluate_dilema_style(int empatia, int justicia, int bienestar) {
    int max_val = std::max({empatia, justicia, bienestar});
    int min_val = std::min({empatia, justicia, bienestar});
    if (max_val - min_val <= 10) return "Equilibrado";
    if (empatia >= justicia && empatia >= bienestar) {
        return (justicia >= bienestar) ? "Mediador" : "Protector";
    }
    if (justicia >= empatia && justicia >= bienestar) {
        return "Justiciero";
    }
    return "Pragmático";
}

std::string evaluate_dilema_description(const std::string& archetype) {
    if (archetype == "Equilibrado") return "Buscas armonía entre empatía, reglas y bienestar común.";
    if (archetype == "Mediador") return "Priorizas el diálogo y la justicia en comunidad.";
    if (archetype == "Protector") return "Cuidas el bienestar emocional de quienes te rodean.";
    if (archetype == "Justiciero") return "Defiendes las normas y el trato equitativo.";
    return "Tomas decisiones directas orientadas al resultado práctico.";
}

std::array<int, 3> apply_dilema_choice(int empatia, int justicia, int bienestar, int de, int dj, int db) {
    return {
        clamp_int(empatia + de, 0, 100),
        clamp_int(justicia + dj, 0, 100),
        clamp_int(bienestar + db, 0, 100)
    };
}

std::array<int, 4> generate_math_pair(uint32_t seed, int difficulty) {
    uint32_t s = xorshift32(seed == 0 ? 1337u : seed);
    int limit = clamp_int(10 + difficulty * 3, 5, 50);
    int a = static_cast<int>(s % limit) + 1;
    s = xorshift32(s);
    int b = static_cast<int>(s % limit) + 1;
    s = xorshift32(s);
    int op = static_cast<int>(s % 2); // 0 = +, 1 = -
    if (op == 1 && b > a) std::swap(a, b);
    int correct = (op == 0) ? (a + b) : (a - b);
    return {a, b, op, correct};
}

std::string generate_reflejo_challenge_json(uint32_t seed, int difficulty) {
    using cobaem::parsers::json_escape;
    static const char* COLORS[4] = {"ROJO", "AZUL", "VERDE", "ÁMBAR"};
    static const char* COLOR_HEX[4] = {"#B91C1C", "#1D4ED8", "#15803D", "#B45309"};

    uint32_t s = xorshift32((seed == 0 ? 2026u : seed) * 2654435761u);
    s = xorshift32(s);
    int mode = static_cast<int>(s % 3); // 0=math, 1=mayor, 2=stroop
    s = xorshift32(s);

    std::ostringstream oss;
    if (mode == 0) {
        auto p = generate_math_pair(s, difficulty);
        int a = p[0], b = p[1], op = p[2], correct = p[3];
        int delta = (s % 2 == 0) ? 2 : -1;
        int wrong = correct + delta;
        if (wrong == correct || wrong < 0) wrong = correct + 1;
        bool flip = (s & 4u) != 0u;
        std::string opt1 = std::to_string(flip ? wrong : correct);
        std::string opt2 = std::to_string(flip ? correct : wrong);
        oss << "{\"tipo\":\"math\","
            << "\"prompt\":\"" << a << (op == 0 ? " + " : " - ") << b << " = ?\","
            << "\"inkColor\":\"#FFFFFF\","
            << "\"opt1\":\"" << opt1 << "\","
            << "\"opt2\":\"" << opt2 << "\","
            << "\"correct\":\"" << correct << "\"}";
    } else if (mode == 1) {
        int lim = clamp_int(30 + difficulty * 7, 20, 99);
        int a = static_cast<int>(s % lim) + 1;
        s = xorshift32(s);
        int b = static_cast<int>(s % lim) + 1;
        if (a == b) b = (b % lim) + 1;
        if (a == b) b++;
        int correct = std::max(a, b);
        oss << "{\"tipo\":\"mayor\","
            << "\"prompt\":\"¿Cuál es mayor?\","
            << "\"inkColor\":\"#FFFFFF\","
            << "\"opt1\":\"" << a << "\","
            << "\"opt2\":\"" << b << "\","
            << "\"correct\":\"" << correct << "\"}";
    } else {
        int word_idx = static_cast<int>(s % 4);
        s = xorshift32(s);
        int ink_idx = static_cast<int>(s % 4);
        if (ink_idx == word_idx) ink_idx = (ink_idx + 1) % 4;
        bool flip = (s & 2u) != 0u;
        const char* opt1 = flip ? COLORS[word_idx] : COLORS[ink_idx];
        const char* opt2 = flip ? COLORS[ink_idx] : COLORS[word_idx];
        oss << "{\"tipo\":\"stroop\","
            << "\"prompt\":\"" << json_escape(COLORS[word_idx]) << "\","
            << "\"hint\":\"Elige el color de la tinta\","
            << "\"inkColor\":\"" << COLOR_HEX[ink_idx] << "\","
            << "\"opt1\":\"" << json_escape(opt1) << "\","
            << "\"opt2\":\"" << json_escape(opt2) << "\","
            << "\"correct\":\"" << json_escape(COLORS[ink_idx]) << "\"}";
    }
    return oss.str();
}

} // namespace cobaem::games
