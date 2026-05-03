import sbt._
import sbt.Keys._

object ProjectSettingsOps {

  implicit class ProjectOps(val prj: Project) extends AnyVal {
    def withBetterMonadicFor: Project =
      prj.settings(addCompilerPlugin("com.olegpy" %% "better-monadic-for" % "0.3.1"))

    def withKindProjector: Project =
      prj.settings(addCompilerPlugin("org.typelevel" % "kind-projector" % "0.13.3" cross CrossVersion.full))

    import Versions.scala._
    def withCrossVersions: Project = prj.settings(crossScalaVersions := List(scalaVersion2_12, scalaVersion2_13))
  }
}