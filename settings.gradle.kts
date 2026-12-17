val currentJava = JavaVersion.current()
if (currentJava != JavaVersion.VERSION_25) {
    throw GradleException("I-TTS requires JDK 25 to run Gradle (current Java: $currentJava). Set JAVA_HOME to your JDK 25 installation.")
}

rootProject.name = "I-TTS"
include("core")
include("selfhost")
