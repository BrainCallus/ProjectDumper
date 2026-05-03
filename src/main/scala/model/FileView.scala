package model

import java.nio.file.Path

final case class FileView(path: Path, content: String, level: Option[Int], err: Option[Throwable] = None) {
  // todo: handle UnsupportedOperationException
  def fileName: String = path.toFile.getName
}
