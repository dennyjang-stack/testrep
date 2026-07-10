plugins {
    // Java 21 toolchain을 로컬에 설치된 JDK와 무관하게 자동 프로비저닝하기 위한 리졸버.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "board"
