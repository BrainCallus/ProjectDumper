import Versions.V
import sbt.librarymanagement.ModuleID
import sbt.librarymanagement.syntax.*

object Dependencies {
  object cats {
    val core   = "org.typelevel"     %% "cats-core"       % V.catsCore
    val effect = "org.typelevel"     %% "cats-effect"     % V.catsEffect
    val std    = "org.typelevel"     %% "cats-effect-std" % V.catsEffect
    val nio    = "io.github.akiomik" %% "cats-nio-file"   % V.catsNioFile

    def * : Seq[ModuleID] = Seq(core, effect, std, nio)
  }

  object circe {
    val core              = "io.circe" %% "circe-core"
    val generic           = "io.circe" %% "circe-generic"
    val parser            = "io.circe" %% "circe-parser"
    def * : Seq[ModuleID] = Seq(core, generic, parser).map(_ % V.circe)
  }

  object tofu {
    val core              = "tf.tofu" %% "tofu-core-ce3"                 % V.tofu
    val tagless           = "tf.tofu" %% "derevo-cats-tagless"           % V.derevo
    val cats           = "tf.tofu" %% "derevo-cats"           % V.derevo
    val tethys            = "tf.tofu" %% "derevo-tethys"                 % V.derevo
    val pureconfigDerevo  = "tf.tofu" %% "derevo-pureconfig"             % V.derevo

    def * : Seq[ModuleID] = Seq(
      core,
      cats,
      tagless,
      tethys,
      pureconfigDerevo,
    )
  }

  object pureconfig {
    val pureconfig           = "com.github.pureconfig" %% "pureconfig"             % V.pureConfig
    val pureconfigEnumeratum = "com.github.pureconfig" %% "pureconfig-enumeratum"  % V.pureConfig
    val pureconfigCats       = "com.github.pureconfig" %% "pureconfig-cats"        % V.pureConfig
    val pureconfigCatsEffect = "com.github.pureconfig" %% "pureconfig-cats-effect" % V.pureConfig
    val pureconfigSttp       = "com.github.pureconfig" %% "pureconfig-sttp"        % V.pureConfig

    def * : Seq[ModuleID] = Seq(pureconfig, pureconfigEnumeratum, pureconfigCats, pureconfigCatsEffect, pureconfigSttp)
  }
}
