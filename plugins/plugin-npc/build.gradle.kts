dependencies {
    compileOnly(project(":plugins:plugin-cooking"))
    compileOnly(project(":plugins:plugin-fishing"))
    compileOnly(project(":plugins:plugin-forestry"))
    compileOnly(project(":plugins:plugin-island"))
    compileOnly(project(":plugins:plugin-runtime"))
    compileOnly(libs.bettermodel.bukkit.api)
    implementation(libs.koin.core)

    // Default offers are built from the runtime's value providers and keyed by NpcType, which refers to BetterModel
    testImplementation(project(":plugins:plugin-runtime"))
    testImplementation(libs.bettermodel.bukkit.api)
}

// common's shadow jar replaces its plain jar at the same path, so the test classpath must wait for it
tasks.named<Test>("test") {
    dependsOn(":plugins:common:shadowJar")
}
