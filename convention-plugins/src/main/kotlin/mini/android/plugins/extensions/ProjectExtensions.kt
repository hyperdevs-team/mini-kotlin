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

package mini.android.plugins.extensions

import com.android.build.api.dsl.ApplicationExtension
import com.android.build.gradle.LibraryExtension
import org.gradle.api.Project
import org.gradle.api.plugins.JavaPluginExtension
import org.gradle.api.provider.Provider
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.internal.publication.DefaultMavenPom
import org.gradle.kotlin.dsl.configure
import org.gradle.plugins.signing.SigningExtension
import java.util.Properties

data class Version(val name: String, val code: Int)

internal fun Project.applyVersioning(): Version {
    val name = providers.fileContents(rootProject.layout.projectDirectory.file(".version"))
        .asText.get().trim()
    val match = Regex("(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)\\.(0|[1-9][0-9]*)")
        .matchEntire(name) ?: error(".version must contain a stable semantic version (major.minor.patch)")
    val (major, minor, patch) = match.destructured
    require(minor.toInt() < 1000 && patch.toInt() < 1000) {
        "The sample app version code supports minor and patch values below 1000"
    }
    val code = Math.addExact(
        Math.addExact(Math.multiplyExact(major.toInt(), 1_000_000), minor.toInt() * 1_000),
        patch.toInt()
    )
    return Version(name, code)
}

internal fun Project.applyAndroidAppVersioning(versionName: String, versionCode: Int) {
    project.extensions.configure<ApplicationExtension>{
        defaultConfig {
            this.versionName = versionName
            this.versionCode = versionCode
        }
    }
}

internal fun Project.applyAndroidLibPublishing(versionName: String) {
    val publishingName = "release"

    pluginManager.apply("maven-publish")
    configurePublicationSigning()

    project.extensions.configure<LibraryExtension> {
        publishing {
            singleVariant(publishingName) {
                withSourcesJar()
                withJavadocJar()
            }
        }
    }

    project.afterEvaluate {
        project.extensions.configure<PublishingExtension> {
            publications {
                val publication = create(publishingName, MavenPublication::class.java) {
                    from(components.getByName(publishingName))

                    artifactId = project.name
                    version = versionName

                    (pom as DefaultMavenPom).setMetadata(
                        project.name,
                        versionName
                    )
                }
                project.extensions.getByType(SigningExtension::class.java).sign(publication)
            }
        }
    }
}

internal fun Project.applyJavaLibPublishing(versionName: String) {
    val publishingName = "maven"

    pluginManager.apply("java")
    pluginManager.apply("maven-publish")
    configurePublicationSigning()

    project.extensions.configure<JavaPluginExtension> {
        withSourcesJar()
        withJavadocJar()
    }

    project.extensions.configure<PublishingExtension> {
        publications {
            val publication = create(publishingName, MavenPublication::class.java) {
                from(components.getByName("java"))

                artifactId = project.name
                version = versionName

                (pom as DefaultMavenPom).setMetadata(
                    project.name,
                    versionName
                )
            }
            project.extensions.getByType(SigningExtension::class.java).sign(publication)
        }
    }
}

private fun Project.configurePublicationSigning() {
    pluginManager.apply("signing")
    extensions.configure<SigningExtension> {
        val key = providers.environmentVariable("MAVEN_SIGNING_KEY")
            .orElse(localPublishingProperty("mavenSigningKey"))
            .orElse(providers.gradleProperty("mavenSigningKey")).orNull
        if (key != null) {
            val password = providers.environmentVariable("MAVEN_SIGNING_PASSWORD")
                .orElse(localPublishingProperty("mavenSigningPassword"))
                .orElse(providers.gradleProperty("mavenSigningPassword")).orNull
            useInMemoryPgpKeys(key, password)
        }
    }
}

private fun Project.localPublishingProperty(name: String): Provider<String> = providers
    .fileContents(rootProject.layout.projectDirectory.file("publishing.properties"))
    .asText.map { text ->
        Properties().apply { load(text.reader()) }.getProperty(name)
    }
