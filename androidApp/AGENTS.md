# androidApp/ — Android shell

## What goes here
- Activities, Application, AndroidManifest.xml, res/ resources
- **Business logic always goes in shared/, UI always goes in composeApp/**

## Common commands
- Install:  `./gradlew :androidApp:installDebug`

## Watch out
- New permissions require an AndroidManifest.xml change and **an update to this file**
- Before changing minSdk, check API compatibility for what shared/ uses
- 