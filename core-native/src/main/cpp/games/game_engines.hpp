#pragma once

#include <array>
#include <cstdint>
#include <string>

namespace cobaem::games {

// Motor de física de Hormiga Run (port fiel del original HormigaRunKt).
class HormigaEngine {
public:
    HormigaEngine();

    void reset_and_start();
    void jump_press();
    void jump_release();
    // Avanza la simulación dt_ms milisegundos.
    // Devuelve: [antHeight, obstacleX, speed, score, playing(0/1), gameOver(0/1)]
    std::array<float, 6> step(float dt_ms);

    int score() const { return score_; }
    bool is_playing() const { return playing_; }
    bool is_game_over() const { return game_over_; }

private:
    float next_unit_float();

    bool playing_ = false;
    bool game_over_ = false;
    int score_ = 0;
    float score_accum_ms_ = 0.0f;
    float speed_ = 6.0f;
    float obstacle_x_ = 1500.0f;
    float ant_height_ = 0.0f;
    float ant_velocity_ = 0.0f;
    uint32_t rng_state_ = 0xC0BA3E17u;
};

// Motor de Dilemas en 10 Segundos.
std::string evaluate_dilema_style(int empatia, int justicia, int bienestar);
std::string evaluate_dilema_description(const std::string& archetype);
std::array<int, 3> apply_dilema_choice(int empatia, int justicia, int bienestar, int de, int dj, int db);

// Motor de Reflejo Matemático / Lógico (2P): math, mayor, stroop.
std::string generate_reflejo_challenge_json(uint32_t seed, int difficulty);
std::array<int, 4> generate_math_pair(uint32_t seed, int difficulty);

} // namespace cobaem::games
