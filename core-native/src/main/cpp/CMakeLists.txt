cmake_minimum_required(VERSION 3.22.1)
project("cobaem_core" LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    sqlite3_static
    STATIC
    third_party/sqlite3/sqlite3.c
)

target_compile_definitions(
    sqlite3_static
    PUBLIC
        SQLITE_THREADSAFE=1
        SQLITE_OMIT_LOAD_EXTENSION=1
        SQLITE_ENABLE_FTS5=0
)

target_include_directories(
    sqlite3_static
    PUBLIC
        third_party/sqlite3
)

add_library(
    cobaem_core
    SHARED
    cobaem_core.cpp
    domain/grade_calculator.cpp
    parsers/siades_parser.cpp
    db/database.cpp
    games/game_engines.cpp
)

target_include_directories(
    cobaem_core
    PRIVATE
        ${CMAKE_CURRENT_SOURCE_DIR}
        ${CMAKE_CURRENT_SOURCE_DIR}/third_party/sqlite3
)

target_compile_options(
    cobaem_core
    PRIVATE
        -O2
        -Wall
        -Wextra
)

find_library(log-lib log)

target_link_libraries(
    cobaem_core
    sqlite3_static
    ${log-lib}
)
