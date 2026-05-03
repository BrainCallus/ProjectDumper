package config

import derevo.derive
import derevo.pureconfig.{pureconfigReader, pureconfigWriter}
import pureconfig.ConfigReader
import pureconfig.generic.semiauto.deriveReader

@derive(pureconfigReader, pureconfigWriter)
case class AppConfig(
  settings: PathsSettings,
  excludedConfig: ExcludedConfig,
)

object AppConfig {
  implicit lazy val appConfigReader: ConfigReader[AppConfig] = deriveReader[AppConfig]
}
