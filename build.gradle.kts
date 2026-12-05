/*
 * Copyright 2024 HyperDevs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

import java.util.Properties
import java.time.Duration

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false

    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.kapt) apply false
    alias(libs.plugins.kotlin.ksp) apply false

    alias(libs.plugins.versions)

    alias(libs.plugins.nmcp.aggregation)
    alias(libs.plugins.nmcp.publisher) apply false
}

allprojects {
    group = "io.github.hyperdevs-team.mini"
}

fun localPublishingProperty(name: String) = providers
    .fileContents(layout.projectDirectory.file("publishing.properties"))
    .asText.map { text ->
        Properties().apply { load(text.reader()) }.getProperty(name)
    }

nmcpAggregation {
    centralPortal {
        username = providers.environmentVariable("MAVEN_CENTRAL_USERNAME")
            .orElse(localPublishingProperty("mavenCentralUsername"))
            .orElse(providers.gradleProperty("mavenCentralUsername"))
        password = providers.environmentVariable("MAVEN_CENTRAL_PASSWORD")
            .orElse(localPublishingProperty("mavenCentralPassword"))
            .orElse(providers.gradleProperty("mavenCentralPassword"))
        publishingType = "AUTOMATIC"
        publishingTimeout = Duration.ofHours(1)
    }
}

dependencies {
    nmcpAggregation(project(":mini-common"))
    nmcpAggregation(project(":mini-android"))
    nmcpAggregation(project(":mini-processor"))
    nmcpAggregation(project(":mini-kodein"))
    nmcpAggregation(project(":mini-kodein-android"))
    nmcpAggregation(project(":mini-kodein-android-compose"))
    nmcpAggregation(project(":mini-testing"))
}

tasks {
    val clean by registering(Delete::class) {
        delete(rootProject.layout.buildDirectory.asFile.get())
    }
}
