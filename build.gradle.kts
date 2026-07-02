plugins {
    id("java")
}

group = "org.example"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.typesafe.akka:akka-actor-typed_2.13:2.6.21")
    implementation("com.typesafe.akka:akka-slf4j_2.13:2.6.21")
    implementation("org.slf4j:slf4j-simple:2.0.13")
    implementation(fileTree("libs") { include("*.jar") })
}

tasks.test {
    useJUnitPlatform()
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}