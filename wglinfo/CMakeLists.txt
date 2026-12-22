cmake_minimum_required (VERSION 3.5)

project (wglinfo)

set (APP_VERSION_MAJOR 1)
set (APP_VERSION_MINOR 0)

# compiler flags
set (CMAKE_CXX_STANDARD 11)
if (MSVC)
  set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} /fp:precise /EHa /MP")
  string (REGEX REPLACE "/EHsc" "" CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS}")
  add_definitions (-D_CRT_SECURE_NO_WARNINGS -D_CRT_NONSTDC_NO_DEPRECATE)
  # static linking with CRT
  set (CMAKE_CXX_FLAGS_RELEASE "${CMAKE_CXX_FLAGS_RELEASE} /MT")
  #set (CMAKE_CXX_FLAGS_DEBUG "${CMAKE_CXX_FLAGS_DEBUG} /MTd")
elseif (EMSCRIPTEN)
  set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fexceptions -fPIC")
  set (CMAKE_EXE_LINKER_FLAGS "${CMAKE_EXE_LINKER_FLAGS} -s MAX_WEBGL_VERSION=2")
  set (CMAKE_EXECUTABLE_SUFFIX ".html")
else()
  set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -fexceptions -fPIC")
  if (WIN32)
    # force static linking to gcc C++ runtime libraries
    set (CMAKE_EXE_LINKER_FLAGS "-static-libgcc -static-libstdc++ ${CMAKE_EXE_LINKER_FLAGS}")
  endif()
endif()
if (WIN32)
  add_definitions(-DUNICODE)

  # prevent implicit linkage with 'default' libraries
  set (CMAKE_CXX_STANDARD_LIBRARIES "")
  set (CMAKE_C_STANDARD_LIBRARIES "")
endif()

set (BUILD_TREAT_WARNINGS_AS_ERRORS OFF CACHE BOOL "Treat compilation warnings as errors")

# increase compiler warnings level (-W3 for MSVC, -Wextra for GCC)
if (MSVC)
  if (CMAKE_CXX_FLAGS MATCHES "/W[0-4]")
    string (REGEX REPLACE "/W[0-4]" "/W3" CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS}")
  else()
    set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} /W3")
  endif()
  if (BUILD_TREAT_WARNINGS_AS_ERRORS)
    set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} /WX")
  endif()
elseif (CMAKE_COMPILER_IS_GNUCC OR CMAKE_COMPILER_IS_GNUCXX OR "${CMAKE_CXX_COMPILER_ID}" STREQUAL "Clang")
  set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -Wall -Wextra")
  if (BUILD_TREAT_WARNINGS_AS_ERRORS)
    set (CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -Werror")    
  endif()
endif()

# Find OpenGL
if (NOT WIN32 AND NOT APPLE AND NOT ANDROID)
  set (OpenGL_GL_PREFERENCE "GLVND")
endif()
if (NOT ANDROID)
  find_package (OpenGL REQUIRED)
endif()

set (USED_INCFILES
  "AndWindow.h"
  "BaseGlContext.h"
  "BaseWindow.h"
  "CocoaWindow.h"
  "CglContext.h"
  "EglGlContext.h"
  "GlxContext.h"
  "NativeGlContext.h"
  "NativeWindow.h"
  "WasmContext.h"
  "WasmWindow.h"
  "WlWindow.h"
  "WntWindow.h"
  "WglContext.h"
  "XwWindow.h"
)
set (USED_SRCFILES
  "BaseGlContext.cpp"
  "CocoaWindow.mm"
  "CglContext.mm"
  "EglGlContext.cpp"
  "GlxContext.cpp"
  "WasmContext.cpp"
  "WasmWindow.cpp"
  "WlWindow.cpp"
  "WntWindow.cpp"
  "WglContext.cpp"
  "wglinfo.cpp"
  "XwWindow.cpp"
)
set (USED_JAVAFILES
  "src/com/sview/wglinfo/WglInfoActivity.java"
)
set (GEN_RESFILES "")
if (WIN32)
  set (BUILD_DESC_ARCH "${CMAKE_GENERATOR_PLATFORM}" CACHE STRING "Target build acrhitecture")
  set (BUILD_DESC_TAG  ""                            CACHE STRING "Auxiliary build tag")
  set (WGLINFO_RC_PRODUCTVERSION "")
  if (NOT "${BUILD_DESC_ARCH}" STREQUAL "")
    set (WGLINFO_RC_PRODUCTVERSION "-${BUILD_DESC_ARCH}")
  endif()
  string (TOLOWER "${CMAKE_CXX_COMPILER_ID}-${CMAKE_CXX_COMPILER_VERSION}" BUILD_COMPILER)
  set (WGLINFO_RC_COMMENTS "Built with ${BUILD_COMPILER}${BUILD_DESC_TAG}")
  configure_file ("wglinfo.rc.in"    "${CMAKE_BINARY_DIR}/wglinfo.rc" @ONLY NEWLINE_STYLE CRLF)
  configure_file ("wglinfo.manifest" "${CMAKE_BINARY_DIR}/wglinfo.manifest" COPYONLY)
  set (GEN_RESFILES "${CMAKE_BINARY_DIR}/wglinfo.rc")
else()
  foreach (aFileIter "wglinfo.rc.in" "wglinfo.manifest")
    set_source_files_properties (${aFileIter} PROPERTIES HEADER_FILE_ONLY TRUE)
  endforeach()
endif()
source_group ("Source Files"   FILES ${USED_SRCFILES})
source_group ("Header Files"   FILES ${USED_INCFILES})
source_group ("Resource Files" FILES "wglinfo.rc.in" "wglinfo.manifest" ${GEN_RESFILES})
source_group ("Android Files"  FILES ${USED_JAVAFILES} "AndroidManifest.xml.in" "res/values/strings.xml")
foreach (aFileIter ${USED_JAVAFILES} "AndroidManifest.xml.in" "res/values/strings.xml")
  set_source_files_properties (${aFileIter} PROPERTIES HEADER_FILE_ONLY TRUE)
endforeach()
if (APPLE)
  #set (CMAKE_OSX_DEPLOYMENT_TARGET "10.10" CACHE STRING "Minimum OS X deployment version" FORCE)
else()
  foreach (aFileIter "CglContext.mm" "CocoaWindow.mm")
    set_source_files_properties (${aFileIter} PROPERTIES HEADER_FILE_ONLY TRUE)
  endforeach()
endif()

if (WIN32 OR APPLE OR EMSCRIPTEN OR ANDROID)
  set (USE_WAYLAND OFF)
else()
  set (USE_WAYLAND ON CACHE BOOL "Use Wayland protocol")
endif()

# Find Wayland configuration.
if (USE_WAYLAND)
  add_definitions (-DHAVE_WAYLAND)
  include (FindPkgConfig)
  pkg_check_modules (WAYLAND REQUIRED IMPORTED_TARGET
                     wayland-client>=0.2.7 wayland-cursor>=0.2.7 wayland-egl>=0.2.7 xkbcommon>=0.5.0 wayland-protocols wayland-scanner)
  pkg_get_variable (WAYLAND_PROTOCOLS_DATADIR wayland-protocols pkgdatadir)
  pkg_get_variable (WAYLAND_SCANNER wayland-scanner wayland_scanner)
  message (STATUS "WAYLAND_LINK_LIBRARIES=${WAYLAND_LINK_LIBRARIES}")
  message (STATUS "WAYLAND_PROTOCOLS_DATADIR=${WAYLAND_PROTOCOLS_DATADIR}")
  message (STATUS "WAYLAND_SCANNER=${WAYLAND_SCANNER}")
endif()

# Generate C++ wayland protocols from XML definition using wayland-scanner.
set (WAYLAND_GEN_DIR "${CMAKE_BINARY_DIR}/WaylandProtocols")
macro (generate_wayland_protocol theStage theProtocol)
  set (aProtXml    "${WAYLAND_PROTOCOLS_DATADIR}/${theStage}/${theProtocol}/${theProtocol}.xml")
  set (aProtHppTmp "${WAYLAND_GEN_DIR}/${theProtocol}-client-protocol.h.tmp")
  set (aProtCppTmp "${WAYLAND_GEN_DIR}/${theProtocol}-client-protocol.c.tmp")
  set (aProtHpp    "${WAYLAND_GEN_DIR}/${theProtocol}-client-protocol.h")
  set (aProtCpp    "${WAYLAND_GEN_DIR}/${theProtocol}-client-protocol.c")

  file (MAKE_DIRECTORY "${WAYLAND_GEN_DIR}")
  execute_process (COMMAND "${WAYLAND_SCANNER}" client-header "${aProtXml}" "${aProtHppTmp}"
    WORKING_DIRECTORY ${CMAKE_BINARY_DIR}
  )
  execute_process (COMMAND "${WAYLAND_SCANNER}" private-code  "${aProtXml}" "${aProtCppTmp}"
    WORKING_DIRECTORY ${CMAKE_BINARY_DIR}
  )
  configure_file ("${aProtHppTmp}" "${aProtHpp}" COPYONLY)
  configure_file ("${aProtCppTmp}" "${aProtCpp}" COPYONLY)

  target_sources (${PROJECT_NAME} PRIVATE ${aProtHpp} ${aProtCpp})
  target_include_directories (${PROJECT_NAME} PRIVATE ${WAYLAND_GEN_DIR})
endmacro()

# main project target
if (ANDROID)
  add_library (${PROJECT_NAME} SHARED
    ${USED_SRCFILES} ${USED_INCFILES} ${USED_JAVAFILES}
    AndroidManifest.xml.in res/values/strings.xml
    ../README.md ../LICENSE.txt
  )
else()
  add_executable (${PROJECT_NAME}
    ${USED_SRCFILES} ${USED_INCFILES} ${GEN_RESFILES} ${USED_JAVAFILES}
    wglinfo.rc.in wglinfo.manifest
    ../README.md ../LICENSE.txt
  )
endif()
if (USE_WAYLAND)
  generate_wayland_protocol (stable xdg-shell)
  target_link_libraries (${PROJECT_NAME} PRIVATE ${WAYLAND_LINK_LIBRARIES})
endif()

target_link_libraries (${PROJECT_NAME} PRIVATE ${OPENGL_LIBRARIES})
if (WIN32)
  target_link_libraries (${PROJECT_NAME} PRIVATE gdi32 user32)
elseif (APPLE)
  target_link_libraries (${PROJECT_NAME} PRIVATE "-framework CoreGraphics" "-framework Appkit" objc)
elseif (EMSCRIPTEN)
  #
elseif (ANDROID)
  target_link_libraries (${PROJECT_NAME} PRIVATE EGL GLESv2)
elseif (UNIX)
  target_link_libraries (${PROJECT_NAME} PRIVATE EGL)
  target_link_libraries (${PROJECT_NAME} PRIVATE X11)
  target_link_libraries (${PROJECT_NAME} PRIVATE dl)
  target_link_libraries (${PROJECT_NAME} PRIVATE pthread)
endif()

# force static linking to winpthreads
if (WIN32 AND CMAKE_COMPILER_IS_GNUCXX)
  target_link_libraries (${PROJECT_NAME} PRIVATE -static gcc stdc++ winpthread -dynamic)
endif()

# install target
install (TARGETS "${PROJECT_NAME}"
         RUNTIME DESTINATION "${CMAKE_INSTALL_PREFIX}"
         LIBRARY DESTINATION "${CMAKE_INSTALL_PREFIX}"
         PERMISSIONS OWNER_READ OWNER_WRITE OWNER_EXECUTE GROUP_READ GROUP_EXECUTE WORLD_READ WORLD_EXECUTE)
if (EMSCRIPTEN)
  install (FILES ${CMAKE_CURRENT_BINARY_DIR}/${PROJECT_NAME}.wasm
           DESTINATION "${CMAKE_INSTALL_PREFIX}")
  install (FILES ${CMAKE_CURRENT_BINARY_DIR}/${PROJECT_NAME}.js
           DESTINATION "${CMAKE_INSTALL_PREFIX}")
  install (FILES ${CMAKE_CURRENT_BINARY_DIR}/${PROJECT_NAME}.data
           DESTINATION "${CMAKE_INSTALL_PREFIX}" OPTIONAL)
endif()

# assemble APK file
if (ANDROID)
  find_package (Java REQUIRED)
  set (ANDROID_PLATFORM    "android-26.jar" CACHE FILEPATH "Path to android-26.jar")
  set (ANDROID_BUILD_TOOLS "" CACHE PATH "Path to Android build tools (aapt, dx, zipalign, etc.)")
  find_program (TOOL_AAPT     NAMES aapt     PATHS ${ANDROID_BUILD_TOOLS} NO_DEFAULT_PATH)
  find_program (TOOL_DX       NAMES dx       PATHS ${ANDROID_BUILD_TOOLS} NO_DEFAULT_PATH)
  find_program (TOOL_ZIPALIGN NAMES zipalign PATHS ${ANDROID_BUILD_TOOLS} NO_DEFAULT_PATH)
  if (NOT TOOL_AAPT)
    message (FATAL_ERROR "could not find aapt, please set ANDROID_BUILD_TOOLS variable" )
  endif()
  if (NOT TOOL_DX)
    message (FATAL_ERROR "could not find dx, please set ANDROID_BUILD_TOOLS variable" )
  endif()
  if (NOT TOOL_ZIPALIGN)
    message (FATAL_ERROR "could not find zipalign, please set ANDROID_BUILD_TOOLS variable" )
  endif()

  # generate APK manifest file with version codes (should be incremented for each release)
  # WGLINFO_APK_VERSIONCODE and WGLINFO_APK_VERSIONNAME configured in root CMakeLists.txt
  set (WGLINFO_APK_MANIFEST "${CMAKE_BINARY_DIR}/AndroidManifest.xml")
  configure_file ("${CMAKE_CURRENT_SOURCE_DIR}/AndroidManifest.xml.in" "${WGLINFO_APK_MANIFEST}")

  # compile APK resources
  set (AAPT_RESOURCES_OUTPUT_DIR "${CMAKE_BINARY_DIR}/java/gen")
  set (AAPT_RESOURCES_OUTPUT "${AAPT_RESOURCES_OUTPUT_DIR}/com/sview/wglinfo/R.java")
  add_custom_command (OUTPUT ${AAPT_RESOURCES_OUTPUT} DEPENDS ${WGLINFO_APK_MANIFEST} VERBATIM
    COMMAND ${TOOL_AAPT} package -v -f -m -S ${CMAKE_CURRENT_SOURCE_DIR}/res -J ${AAPT_RESOURCES_OUTPUT_DIR} -M ${WGLINFO_APK_MANIFEST} -I ${ANDROID_PLATFORM}
    COMMENT "Calling aapt to generate R.java for APK resources...")
  add_custom_target (genjavares ALL DEPENDS ${AAPT_RESOURCES_OUTPUT})

  # compile Java files
  set (JAVAC_OUTPUT_DIR "${CMAKE_BINARY_DIR}/java/classes")
  set (JAVAC_INPUT)
  set (JAVAC_OUTPUT)
  foreach (aJavaFile ${USED_JAVAFILES})
    get_filename_component (aFileBase ${aJavaFile} NAME_WE)
    list (APPEND JAVAC_INPUT ${CMAKE_CURRENT_SOURCE_DIR}/src/com/sview/wglinfo/${aFileBase}.java)
    # actually javac might generate multiple '.class' files out of a single '.java' (like anonymous 'Runnable' implementations)
    list (APPEND JAVAC_OUTPUT ${JAVAC_OUTPUT_DIR}/com/sview/wglinfo/${aFileBase}.class)
  endforeach()
  # R.java -> R.class
  list (APPEND JAVAC_INPUT  ${AAPT_RESOURCES_OUTPUT})
  list (APPEND JAVAC_OUTPUT ${JAVAC_OUTPUT_DIR}/com/sview/wglinfo/R.class)

  # javac has dropped support for '-source/-target 7' since JDK 20;
  # '--release' is available since JDK 9 and sets the platform classes automatically
  if (Java_VERSION VERSION_GREATER_EQUAL "9")
    set (JAVAC_FLAGS "--release" "8")
  else()
    set (JAVAC_FLAGS "-source" "1.8" "-target" "1.8")
  endif()

  add_custom_command (OUTPUT ${JAVAC_OUTPUT} DEPENDS ${JAVAC_INPUT} VERBATIM
    COMMAND ${Java_JAVAC_EXECUTABLE} ${JAVAC_FLAGS} -d ${JAVAC_OUTPUT_DIR} -classpath ${ANDROID_PLATFORM} -sourcepath ${CMAKE_CURRENT_SOURCE_DIR}/src:${AAPT_RESOURCES_OUTPUT_DIR} ${JAVAC_INPUT}
    COMMENT "Calling Java compiler ${Java_JAVAC_EXECUTABLE}...")
  add_custom_target (javac ALL DEPENDS ${JAVAC_OUTPUT})

  # compile .class files into .dex
  set (WGLINFO_DEX_OUTPUT "${CMAKE_BINARY_DIR}/classes.dex")
  add_custom_command (OUTPUT ${WGLINFO_DEX_OUTPUT} DEPENDS ${JAVAC_OUTPUT} VERBATIM
    COMMAND ${TOOL_DX} --dex --verbose --output=${WGLINFO_DEX_OUTPUT} ${JAVAC_OUTPUT_DIR}
    COMMENT "Calling dx compiler...")
  add_custom_target (javadx ALL DEPENDS ${WGLINFO_DEX_OUTPUT})

  # generate debug APK signing key
  set (ANDROID_KEYSTORE          "${CMAKE_BINARY_DIR}/wglinfo_debug.key" CACHE STRING "Path to keystore file")
  set (ANDROID_KEYSTORE_PASSWORD "wglinfo_pswd"                          CACHE STRING "Keystore password")
  set (ANDROID_KEY               "wglinfo android key"                   CACHE STRING "Signing key name in keystore")
  set (ANDROID_KEY_PASSWORD      "wglinfo_pswd"                          CACHE STRING "Signing key password")
  find_program (TOOL_KEYTOOL NAMES keytool PATHS ${JAVA_HOME})
  add_custom_command (OUTPUT ${ANDROID_KEYSTORE} VERBATIM
    COMMAND ${TOOL_KEYTOOL} -genkeypair -validity 1000 -dname "CN=wglinfo_dummy,O=Android,C=JPN" -keystore ${ANDROID_KEYSTORE} -storepass ${ANDROID_KEYSTORE_PASSWORD} -keypass ${ANDROID_KEY_PASSWORD} -alias ${ANDROID_KEY} -keyalg RSA -v
    COMMENT "Generating debug signing key...")
  add_custom_target (wglinfo_keystore_debug DEPENDS ${ANDROID_KEYSTORE})

  # place the library into the APK folder layout: <apkRoot>/lib/<abi>/libwglinfo.so
  set_target_properties (${PROJECT_NAME} PROPERTIES
    LIBRARY_OUTPUT_DIRECTORY "${CMAKE_BINARY_DIR}/$<CONFIG>/lib/${CMAKE_ANDROID_ARCH_ABI}")

  # copy libc++_shared.so when the shared STL is used
  set (aSysRootArch "${CMAKE_ANDROID_ARCH_ABI}-linux-android")
  if ("${CMAKE_ANDROID_ARCH_ABI}" STREQUAL "arm64-v8a")
    set (aSysRootArch "aarch64-linux-android")
  elseif ("${CMAKE_ANDROID_ARCH_ABI}" STREQUAL "armeabi-v7a")
    set (aSysRootArch "arm-linux-androideabi")
  endif ()
  if ("${CMAKE_ANDROID_STL_TYPE}" STREQUAL "c++_shared")
    add_custom_command (TARGET ${PROJECT_NAME} POST_BUILD
      COMMAND ${CMAKE_COMMAND} -E copy_if_different
              "${CMAKE_ANDROID_NDK}/toolchains/llvm/prebuilt/linux-x86_64/sysroot/usr/lib/${aSysRootArch}/libc++_shared.so"
              "$<TARGET_FILE_DIR:${PROJECT_NAME}>/")
  endif()

  # build signed APK file
  set (WGLINFO_APK_ROOT     "$<TARGET_FILE_DIR:${PROJECT_NAME}>/../..")
  set (WGLINFO_APK_UNSIGNED "${CMAKE_BINARY_DIR}/wglinfo-$<CONFIG>.unsigned.apk.tmp")
  set (WGLINFO_APK_SIGNED   "${CMAKE_BINARY_DIR}/wglinfo-$<CONFIG>.signed.apk.tmp")
  set (WGLINFO_APK_FINAL    "${CMAKE_BINARY_DIR}/wglinfo-$<CONFIG>.apk")
  add_custom_command (TARGET ${PROJECT_NAME} POST_BUILD VERBATIM
    COMMAND ${CMAKE_COMMAND} -E remove -f ${WGLINFO_APK_UNSIGNED}
    COMMAND ${CMAKE_COMMAND} -E copy ${WGLINFO_DEX_OUTPUT} ${WGLINFO_APK_ROOT}/
    COMMAND ${TOOL_AAPT} package -f -M ${WGLINFO_APK_MANIFEST} -S ${CMAKE_CURRENT_SOURCE_DIR}/res -I ${ANDROID_PLATFORM} -F ${WGLINFO_APK_UNSIGNED} ${WGLINFO_APK_ROOT}
    COMMAND ${Java_JARSIGNER_EXECUTABLE} -sigalg SHA1withRSA -digestalg SHA1 -keystore ${ANDROID_KEYSTORE} -storepass ${ANDROID_KEYSTORE_PASSWORD} -keypass ${ANDROID_KEY_PASSWORD}
            -verbose
            -signedjar ${WGLINFO_APK_SIGNED} ${WGLINFO_APK_UNSIGNED} ${ANDROID_KEY}
    COMMAND ${TOOL_ZIPALIGN} -v -f 4 ${WGLINFO_APK_SIGNED} ${WGLINFO_APK_FINAL}
    COMMENT "Building APK...")
  add_dependencies (${PROJECT_NAME} javadx wglinfo_keystore_debug)

endif()
