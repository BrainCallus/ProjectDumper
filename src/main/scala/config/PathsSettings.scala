package config

import derevo.derive
import derevo.pureconfig.{pureconfigReader, pureconfigWriter}

import java.nio.file.Path

@derive(pureconfigReader, pureconfigWriter)
final case class PathsSettings(sourceDir: Path, destDir: Path, fileName: String)
