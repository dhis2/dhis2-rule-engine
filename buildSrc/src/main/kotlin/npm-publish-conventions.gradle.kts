import dev.petuska.npm.publish.extension.domain.NpmAccess
import dev.petuska.npm.publish.task.NodeExecTask
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsSetupTask

plugins {
    id("dev.petuska.npm.publish")
}

project.afterEvaluate {
    // npm-publish 3.5.x derives nodeHome from NodeJsSetupTask.getDestination(), which was removed in
    // Kotlin Gradle Plugin 2.4. Wire it explicitly from destinationProvider so that code path is skipped.
    val nodeJsSetup = tasks.named<NodeJsSetupTask>("kotlinNodeJsSetup")
    tasks.withType<NodeExecTask>().configureEach { dependsOn(nodeJsSetup) }

    npmPublish {
        nodeHome.set(layout.dir(nodeJsSetup.flatMap { it.destinationProvider.asFile }))
        access.set(NpmAccess.PUBLIC)
        packages {
            named("js") {
                scope.set("dhis2")
                packageName.set("rule-engine")
                readme.set(File("./README.md"))
                packageJson {
                    "module" by "${project.name}.mjs"
                    "main" by "${project.name}.js"
                    "exports" by {
                        "." by {
                            "import" by "./${project.name}.mjs"
                            "require" by "./${project.name}.js"
                        }
                    }
                    "contributors" by Props.DEVELOPERS.map { developer ->
                        "${developer.name} <${developer.email}>"
                    }
                    "description" by Props.DESCRIPTION
                    "license" by Props.LICENSE_NAME
                    "repository" by {
                        "type" by Props.REPOSITORY_TYPE
                        "url" by Props.REPOSITORY_URL
                    }
                    "publishConfig" by {
                        "access" by "public"
                    }
                    "private" by false
                }
            }
        }
    }
}
