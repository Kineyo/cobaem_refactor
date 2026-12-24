cmake_minimum_required(VERSION 3.22.1)
project("cobaem_core" LANGUAGES CXX)

add_library(
    cobaem_core
    SHARED
    cobaem_core.cpp
)

find_library(log-lib log)

target_link_libraries(
    cobaem_core
    ${log-lib}
)
