plugins {
    id("org.jetbrains.dokka")
}

repositories { mavenCentral() }

dependencies {
    dokka(project(":API"))
    dokka(project(":API-Desktop-Hook"))
    dokka(project(":API-Mobile-Hook"))
    dokka(project(":API-Desktop-Tools"))
    dokka(project(":API-Render-Tools"))
}

dokka {
    moduleName.set(rootProject.name)
    dokkaPublications.named("html") {
        outputDirectory.set(layout.projectDirectory.dir("pages/snapshot"))
    }
}
