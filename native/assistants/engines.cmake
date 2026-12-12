# mtmd normally sits behind LLAMA_BUILD_TOOLS. Build just its library.
set(MTMD_DIR "${LLAMA_CPP_DIR}/tools/mtmd")
add_library(banana_mtmd STATIC
   "${MTMD_DIR}/mtmd.cpp" "${MTMD_DIR}/mtmd-audio.cpp"
   "${MTMD_DIR}/clip.cpp" "${MTMD_DIR}/mtmd-helper.cpp")
target_include_directories(banana_mtmd PUBLIC "${MTMD_DIR}" PRIVATE "${LLAMA_CPP_DIR}" "${LLAMA_CPP_DIR}/vendor")
target_compile_features(banana_mtmd PRIVATE cxx_std_17)
target_link_libraries(banana_mtmd PUBLIC ggml llama)
target_sources(bananallm PRIVATE "${CMAKE_CURRENT_LIST_DIR}/vision.cpp")
target_link_libraries(bananallm PRIVATE banana_mtmd)
