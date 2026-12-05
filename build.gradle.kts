// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.google.devtools.ksp) apply false
  alias(libs.plugins.secrets) apply false
  alias(libs.plugins.google.services) apply false
}

run {
  val debugKeystoreFile = rootProject.file("debug.keystore")
  val debugKeystoreBase64 = rootProject.file("debug.keystore.base64")
  if (!debugKeystoreFile.exists()) {
    if (debugKeystoreBase64.exists()) {
      debugKeystoreFile.writeBytes(
        java.util.Base64.getMimeDecoder().decode(debugKeystoreBase64.readText())
      )
    } else {
      ProcessBuilder(
        "keytool",
        "-genkeypair",
        "-keystore",
        debugKeystoreFile.absolutePath,
        "-alias",
        "androiddebugkey",
        "-keyalg",
        "RSA",
        "-keysize",
        "2048",
        "-validity",
        "10000",
        "-storepass",
        "android",
        "-keypass",
        "android",
        "-dname",
        "CN=Android Debug,O=Android,C=US",
      )
        .inheritIO()
        .start()
        .waitFor()
    }
  }
}
