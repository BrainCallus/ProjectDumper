package config

import derevo.derive
import derevo.pureconfig.{pureconfigReader, pureconfigWriter}

@derive(pureconfigReader, pureconfigWriter)
final case class ExcludedConfig(excludedPaths: Seq[String])
