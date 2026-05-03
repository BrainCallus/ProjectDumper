import ProjectSettingsOps.ProjectOps

ThisBuild / version := "0.1.0-SNAPSHOT"

ThisBuild / scalaVersion := "2.13.16"
javacOptions ++= Seq("-source", "21", "-target", "21")

lazy val javafxVersion = "23.0.2"

lazy val root = (project in file(".")).withKindProjector.withBetterMonadicFor
  .settings(
    name                       := "ProjectDumper",
    Compile / mainClass        := Some("Main"),
    assembly / mainClass       := Some("Main"),
    assembly / assemblyJarName := "ProjectDumper.jar",
    assembly / assemblyMergeStrategy := {
      case PathList("META-INF", "MANIFEST.MF")    => MergeStrategy.discard
      case PathList("META-INF", _*)               => MergeStrategy.discard
      case PathList("module-info.class")          => MergeStrategy.discard
      case PathList("META-INF", "substitute", _*) => MergeStrategy.concat
      case _                                      => MergeStrategy.first
    },
    libraryDependencies ++=
      Dependencies.cats.* ++
        Dependencies.pureconfig.* ++
        Dependencies.tofu.* ++ Seq(
          "org.scalafx"          %% "scalafx"   % "23.0.1-R34",
          "org.apache.poi"        % "poi"       % "5.3.0",
          "org.apache.poi"        % "poi-ooxml" % "5.3.0",
          "com.github.tototoshi" %% "scala-csv" % "2.0.0",
        ),
    scalacOptions ++= Seq(
      "-Ymacro-annotations",
      "-language:experimental.macros",
    ),
  )

enablePlugins(AssemblyPlugin)
